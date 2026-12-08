package com.cococopi.lodestone.data

import android.content.Context
import android.content.SharedPreferences
import com.cococopi.lodestone.engine.Engine
import com.cococopi.lodestone.model.Addon
import com.cococopi.lodestone.model.AppState
import com.cococopi.lodestone.model.Backup
import com.cococopi.lodestone.model.LogLine
import com.cococopi.lodestone.model.Player
import com.cococopi.lodestone.model.Server
import com.cococopi.lodestone.model.ServerStatus
import com.cococopi.lodestone.net.StatusPing
import com.cococopi.lodestone.service.HostService
import java.net.Inet4Address
import java.net.NetworkInterface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object Repo {

    private lateinit var prefs: SharedPreferences
    private var appContext: Context? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ticker: Job? = null
    private var ticks = 0
    private val emptySince = mutableMapOf<String, Long>()
    private val restartQueue = mutableSetOf<String>()
    private val readyWhitelist = mutableSetOf<String>()
    private val cancelledStarts = mutableSetOf<String>()
    private val deletedServers = mutableSetOf<String>()

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        appContext = context.applicationContext
        prefs = context.getSharedPreferences("lodestone", Context.MODE_PRIVATE)
        load()
        refreshLanIp()
        if (!prefs.getBoolean("seeded", false)) {
            prefs.edit().putBoolean("seeded", true).apply()
            seedFirstRun()
        }
        startTicker()
        _state.value.servers.forEach { refreshStats(it.id) }
    }

    fun message(text: String) {
        _messages.tryEmit(text)
    }

    // ---------------------------------------------------------------- lifecycle

    fun startServer(id: String) {
        val server = find(id) ?: return
        if (server.isOnline || server.isBusy) return
        val context = appContext ?: return
        if (_state.value.servers.any { it.id != id && it.isOnline && it.port == server.port }) {
            updateServer(id) {
                it.copy(
                    status = ServerStatus.CRASHED,
                    stopReason = "Port ${server.port} is already used by another running world. Change the port in this world's settings."
                )
            }
            return
        }
        emptySince.remove(id)
        readyWhitelist.remove(id)
        cancelledStarts.remove(id)
        deletedServers.remove(id)
        updateServer(id) {
            it.copy(
                status = ServerStatus.PREPARING,
                stopReason = null,
                players = emptyList(),
                startedAt = null,
                uptimeMs = 0,
                pingMs = 0
            )
        }
        appendLog(id, "Handing the world to the native engine…", 2)
        appendLog(id, "Working directory: instances/$id", 0)
        HostService.startHosting(context)

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    Engine.start(
                        context = context,
                        serverId = id,
                        motd = server.motd,
                        maxPlayers = server.maxPlayers,
                        port = server.port,
                        viewDistance = server.viewDistance,
                        onlineMode = server.onlineMode,
                        onLine = { line -> scope.launch { handleEngineLine(id, line) } },
                        onExit = { code -> scope.launch { handleEngineExit(id, code) } }
                    )
                }
            }
            result.onFailure { error ->
                if (deletedServers.remove(id)) return@onFailure
                if (cancelledStarts.remove(id)) {
                    updateServer(id) {
                        it.copy(
                            status = ServerStatus.STOPPED,
                            players = emptyList(),
                            pingMs = 0,
                            startedAt = null
                        )
                    }
                    appendLog(id, "Engine start cancelled.", 1)
                    if (_state.value.servers.none { it.isOnline || it.isBusy }) HostService.stopHosting(context)
                    return@onFailure
                }
                updateServer(id) {
                    it.copy(
                        status = ServerStatus.CRASHED,
                        stopReason = error.message ?: "The engine could not start."
                    )
                }
                appendLog(id, error.message ?: "Engine start failed", 3)
                if (_state.value.servers.none { it.isOnline || it.isBusy }) HostService.stopHosting(context)
            }
            result.onSuccess {
                if (deletedServers.remove(id)) {
                    Engine.kill(id)
                    Engine.deleteInstance(context, id)
                    return@onSuccess
                }
                if (cancelledStarts.remove(id)) {
                    appendLog(id, "Start cancelled while the engine was launching; stopping it.", 1)
                    Engine.stop(id)
                    return@onSuccess
                }
                appendLog(id, "Engine process is up. Waiting for the first status response…", 1)
                refreshStats(id)
                awaitOnline(id)
            }
        }
    }

    private fun awaitOnline(id: String) {
        scope.launch {
            val deadline = System.currentTimeMillis() + 5 * 60 * 1000L
            while (isActive && System.currentTimeMillis() < deadline) {
                val server = find(id) ?: return@launch
                if (server.status != ServerStatus.PREPARING) return@launch
                if (!Engine.isRunning(id)) return@launch
                val info = withContext(Dispatchers.IO) {
                    StatusPing.query("127.0.0.1", server.port, 1400)
                }
                if (info != null) {
                    updateServer(id) {
                        it.copy(
                            status = ServerStatus.ONLINE,
                            startedAt = System.currentTimeMillis(),
                            pingMs = info.latencyMs,
                            maxPlayers = if (info.max > 0) info.max else it.maxPlayers
                        )
                    }
                    appendLog(id, "Server is live. Clients ${Engine.clientRange} can join.", 1)
                    refreshStats(id)
                    readyWhitelist.add(id)
                    applyWhitelist(id)
                    message("${server.name} is live")
                    return@launch
                }
                delay(1000)
            }
            val server = find(id) ?: return@launch
            if (server.status == ServerStatus.PREPARING) {
                updateServer(id) {
                    it.copy(
                        status = ServerStatus.CRASHED,
                        stopReason = "The engine did not answer status requests within 5 minutes."
                    )
                }
                appendLog(id, "No status response after 5 minutes. Read the console tail for the first error.", 3)
                Engine.stop(id)
                if (_state.value.servers.none { it.isOnline || it.isBusy }) HostService.stopHosting(appContext)
                save()
            }
        }
    }

    fun stopServer(id: String, reason: String? = null) {
        val server = find(id) ?: return
        if (server.status == ServerStatus.STOPPED || server.status == ServerStatus.STOPPING) return
        if (!Engine.isRunning(id)) {
            if (server.status == ServerStatus.PREPARING) {
                cancelledStarts.add(id)
                updateServer(id) { it.copy(status = ServerStatus.STOPPING) }
                appendLog(id, "Cancelling the engine start…", 2)
                return
            }
            updateServer(id) {
                it.copy(
                    status = ServerStatus.STOPPED,
                    players = emptyList(),
                    pingMs = 0,
                    startedAt = null,
                    stopReason = reason ?: it.stopReason
                )
            }
            appendLog(id, "Engine is not running; world marked offline.", 1)
            if (_state.value.servers.none { it.isOnline || it.isBusy }) HostService.stopHosting(appContext)
            save()
            return
        }
        updateServer(id) { it.copy(status = ServerStatus.STOPPING) }
        appendLog(id, "Sending stop to the engine…", 2)
        Engine.stop(id)
        if (reason != null) {
            scope.launch {
                delay(400)
                updateServer(id) { it.copy(stopReason = reason) }
            }
        }
    }

    fun restartServer(id: String) {
        val server = find(id) ?: return
        if (server.status == ServerStatus.PREPARING) return
        if (!server.isOnline) {
            startServer(id)
            return
        }
        restartQueue.add(id)
        appendLog(id, "Restart requested. The engine will come back automatically.", 2)
        stopServer(id)
    }

    private fun handleEngineExit(id: String, code: Int) {
        val server = find(id) ?: return
        val shouldRestart = restartQueue.remove(id)
        val intentional = server.status == ServerStatus.STOPPING || shouldRestart
        emptySince.remove(id)
        readyWhitelist.remove(id)
        cancelledStarts.remove(id)
        if (intentional) {
            updateServer(id) {
                it.copy(
                    status = ServerStatus.STOPPED,
                    players = emptyList(),
                    pingMs = 0,
                    startedAt = null
                )
            }
            appendLog(id, "Engine stopped (exit code $code).", 1)
            if (shouldRestart) {
                scope.launch {
                    delay(1200)
                    startServer(id)
                }
            }
        } else {
            val reason = if (code == 0) {
                "The engine exited unexpectedly."
            } else {
                "The engine stopped with exit code $code. Open the console log for the last error."
            }
            updateServer(id) {
                it.copy(
                    status = ServerStatus.CRASHED,
                    stopReason = reason,
                    players = emptyList(),
                    pingMs = 0,
                    startedAt = null
                )
            }
            appendLog(id, reason, 3)
        }
        if (_state.value.servers.none { it.isOnline || it.isBusy }) HostService.stopHosting(appContext)
        refreshStats(id)
        save()
    }

    private suspend fun handleEngineLine(id: String, raw: String) {
        val line = stripAnsi(raw).trimEnd()
        if (line.isBlank()) return
        val body = stripPrefix(line)
        val kind = when {
            line.startsWith("Error", true) || line.contains("ERROR", true) -> 3
            line.startsWith("Warning", true) || line.contains("WARNING", true) -> 2
            body.contains("joined the game") || body.contains("left the game") -> 1
            else -> 0
        }
        appendLog(id, body, kind, echoTime = true, rawTime = extractTime(line))

        val joined = Regex("""(?:Player\s+)?(\S+)(?:\s+has)?\s+joined the game""").find(body)
        val left = Regex("""(?:Player\s+)?(\S+)(?:\s+has)?\s+left the game""").find(body)
        if (joined != null) {
            val name = joined.groupValues[1]
            updateServer(id) { s ->
                if (s.players.any { it.name == name }) s
                else s.copy(players = s.players + Player(name))
            }
        }
        if (left != null) {
            val name = left.groupValues[1]
            updateServer(id) { s -> s.copy(players = s.players.filterNot { it.name == name }) }
        }

        if (!find(id)?.isOnline.orFalse() && body.contains("Preparing spawn", true)) {
            // The engine is alive and generating terrain. Status ping confirms readiness.
            appendLog(id, "Terrain generation in progress…", 0)
        }
    }

    // ---------------------------------------------------------------- ticker

    private fun startTicker() {
        if (ticker != null) return
        ticker = scope.launch {
            while (isActive) {
                delay(1000)
                tick()
            }
        }
    }

    private fun tick() {
        ticks++
        val st = _state.value
        var total = st.totalPlayMs
        st.servers.filter { it.isOnline }.forEach { server ->
            total += 1000
            updateServer(server.id) { it.copy(uptimeMs = it.uptimeMs + 1000) }
            if (ticks % 3 == 0) probe(server.id)
            if (ticks % 15 == 0) refreshStats(server.id)
        }
        if (total != st.totalPlayMs) {
            _state.update { it.copy(totalPlayMs = total) }
        }
        if (ticks % 10 == 0) save()
        if (ticks % 15 == 0) refreshLanIp()
        applyBatterySaver()
        if (find(st.selectedId) == null && st.servers.isNotEmpty()) select(st.servers.first().id)
    }

    private fun probe(id: String) {
        val server = find(id) ?: return
        if (!server.isOnline) return
        scope.launch {
            val info = withContext(Dispatchers.IO) {
                StatusPing.query("127.0.0.1", server.port)
            } ?: return@launch
            val current = find(id) ?: return@launch
            if (!current.isOnline) return@launch
            val merged = current.players.toMutableList()
            info.sample.forEach { name ->
                if (merged.none { it.name == name }) merged += Player(name)
            }
            val live = if (info.online < merged.size) merged.take(info.online.coerceAtLeast(0)) else merged
            updateServer(id) {
                it.copy(
                    pingMs = info.latencyMs,
                    players = live,
                    maxPlayers = if (info.max > 0) info.max else it.maxPlayers
                )
            }
            if (readyWhitelist.add(id)) applyWhitelist(id)
        }
    }

    private fun applyBatterySaver() {
        val now = System.currentTimeMillis()
        _state.value.servers.filter { it.isOnline && it.stopWhenEmpty }.forEach { server ->
            if (server.players.isEmpty()) {
                val since = emptySince.getOrPut(server.id) { now }
                if (now - since > 10 * 60 * 1000L) {
                    stopServer(server.id, "Stopped automatically after 10 minutes with nobody playing.")
                }
            } else {
                emptySince.remove(server.id)
            }
        }
    }

    private fun applyWhitelist(id: String) {
        val server = find(id) ?: return
        if (!server.isOnline) return
        Engine.sendCommand(id, "whitelist ${if (server.whitelistEnabled) "on" else "off"}")
        if (server.whitelistEnabled) {
            server.whitelist.forEach { Engine.sendCommand(id, "whitelist add $it") }
        }
    }

    // ---------------------------------------------------------------- worlds

    fun createServer(
        name: String,
        worldName: String,
        motd: String,
        maxPlayers: Int,
        viewDistance: Int,
        onlineMode: Boolean,
        stopWhenEmpty: Boolean
    ): Server {
        val port = (25565..25620).firstOrNull { candidate ->
            _state.value.servers.none { it.port == candidate }
        } ?: 25565
        val server = Server(
            id = UUID.randomUUID().toString(),
            name = name.ifBlank { "Untitled world" },
            worldName = worldName.ifBlank { "world" },
            motd = motd.ifBlank { "A world hosted from a phone" },
            port = port,
            maxPlayers = maxPlayers,
            viewDistance = viewDistance,
            onlineMode = onlineMode,
            stopWhenEmpty = stopWhenEmpty
        )
        _state.update { it.copy(servers = it.servers + server, selectedId = server.id) }
        appendLog(server.id, "World \"${server.worldName}\" created on port $port", 1)
        appendLog(server.id, "Engine payload installs on first start (about 10 MB unpacked).", 0)
        appendLog(server.id, "Press the power key to boot it.", 2)
        save()
        return server
    }

    fun updateServer(id: String, transform: (Server) -> Server) {
        _state.update { st ->
            st.copy(servers = st.servers.map { if (it.id == id) transform(it) else it })
        }
    }

    fun select(id: String?) {
        _state.update { it.copy(selectedId = id) }
        save()
    }

    fun deleteServer(id: String) {
        val context = appContext ?: return
        restartQueue.remove(id)
        readyWhitelist.remove(id)
        cancelledStarts.remove(id)
        deletedServers.add(id)
        Engine.kill(id)
        scope.launch(Dispatchers.IO) { Engine.deleteInstance(context, id) }
        _state.update { st ->
            val remaining = st.servers.filterNot { it.id == id }
            st.copy(
                servers = remaining,
                selectedId = if (st.selectedId == id) remaining.firstOrNull()?.id else st.selectedId,
                logs = st.logs - id
            )
        }
        if (_state.value.servers.none { it.isOnline || it.isBusy }) HostService.stopHosting(context)
        message("World deleted")
        save()
    }

    fun saveSettings(
        id: String,
        name: String,
        motd: String,
        maxPlayers: Int,
        viewDistance: Int,
        port: Int,
        onlineMode: Boolean,
        whitelistEnabled: Boolean,
        stopWhenEmpty: Boolean
    ) {
        val server = find(id) ?: return
        if (port != server.port && _state.value.servers.any { it.id != id && it.port == port && it.isOnline }) {
            message("Port $port is already in use by a running world")
            return
        }
        updateServer(id) {
            it.copy(
                name = name.ifBlank { it.name },
                motd = motd.ifBlank { it.motd },
                maxPlayers = maxPlayers,
                viewDistance = viewDistance,
                port = port,
                onlineMode = onlineMode,
                whitelistEnabled = whitelistEnabled,
                stopWhenEmpty = stopWhenEmpty
            )
        }
        val context = appContext ?: return
        scope.launch(Dispatchers.IO) {
            runCatching {
                Engine.writeSettings(context, id, motd.ifBlank { server.motd }, maxPlayers, port, viewDistance, onlineMode)
            }
            if (server.isOnline) {
                readyWhitelist.add(id)
                applyWhitelist(id)
                message("Saved. Restart the world to apply engine settings.")
            } else {
                message("World settings saved")
            }
        }
    }

    fun setWhitelist(id: String, names: List<String>, enabled: Boolean) {
        updateServer(id) { it.copy(whitelist = names.distinct(), whitelistEnabled = enabled) }
        if (find(id)?.isOnline == true) readyWhitelist.add(id)
        applyWhitelist(id)
        message(
            when {
                enabled && names.isEmpty() -> "Whitelist is on with no names: nobody can join"
                enabled -> "Whitelist enabled"
                else -> "Whitelist disabled"
            }
        )
        save()
    }

    // ---------------------------------------------------------------- console

    fun sendCommand(id: String, raw: String) {
        val server = find(id) ?: return
        val line = raw.trim().removePrefix("/")
        if (line.isEmpty()) return
        appendLog(id, "> $line", 4)
        if (!server.isOnline) {
            appendLog(id, "The engine is not running. Boot the world first.", 3)
            return
        }
        when (line.lowercase()) {
            "stop" -> {
                stopServer(id)
                return
            }
            "restart" -> {
                restartServer(id)
                return
            }
        }
        if (!Engine.sendCommand(id, line)) {
            appendLog(id, "Could not write to the engine. It may be shutting down.", 3)
        }
    }

    // ---------------------------------------------------------------- addons

    fun refreshAddons(id: String) {
        val context = appContext ?: return
        scope.launch(Dispatchers.IO) {
            val addons = Engine.listAddons(context, id)
            updateServer(id) { it.copy(addons = addons) }
        }
    }

    fun setAddonEnabled(id: String, addon: Addon, enabled: Boolean) {
        val context = appContext ?: return
        scope.launch(Dispatchers.IO) {
            Engine.setAddonEnabled(context, id, addon.folder, enabled)
            val addons = Engine.listAddons(context, id)
            updateServer(id) { it.copy(addons = addons) }
            message(
                if (enabled) "${addon.name} enabled · restart to load it"
                else "${addon.name} disabled · restart to unload it"
            )
        }
    }

    // ---------------------------------------------------------------- backups

    fun createBackup(id: String) {
        val context = appContext ?: return
        val server = find(id) ?: return
        if (server.isBusy) {
            message("Wait for the world to settle first")
            return
        }
        appendLog(id, "Packing world, nether, end and settings…", 2)
        scope.launch(Dispatchers.IO) {
            if (server.isOnline) {
                Engine.sendCommand(id, "save-all")
                appendLog(id, "Flushing live chunks before packing…", 0)
                delay(900)
            }
            runCatching {
                Engine.createBackup(context, id, "Snapshot ${server.backups.size + 1}")
            }.onSuccess { backup ->
                updateServer(id) { it.copy(backups = listOf(backup) + it.backups) }
                appendLog(id, "Snapshot written (${formatBytes(backup.sizeBytes)})", 1)
                message("Snapshot created")
                save()
            }.onFailure { error ->
                appendLog(id, "Snapshot failed: ${error.message}", 3)
                message("Snapshot failed")
            }
        }
    }

    fun restoreBackup(id: String, backup: Backup) {
        val context = appContext ?: return
        val server = find(id) ?: return
        if (server.isOnline || server.isBusy) {
            message("Stop the world before restoring a snapshot")
            return
        }
        scope.launch(Dispatchers.IO) {
            appendLog(id, "Restoring ${backup.name}…", 2)
            val ok = Engine.restoreBackup(context, id, backup)
            withContext(Dispatchers.Main) {
                if (ok) {
                    appendLog(id, "World restored from ${backup.name}", 1)
                    message("${backup.name} restored")
                } else {
                    appendLog(id, "Snapshot file is missing", 3)
                    message("Snapshot file is missing")
                }
            }
        }
    }

    fun deleteBackup(id: String, backup: Backup) {
        Engine.deleteBackup(backup)
        updateServer(id) { it.copy(backups = it.backups.filterNot { b -> b.id == backup.id }) }
        message("Snapshot deleted")
        save()
    }

    // ---------------------------------------------------------------- stats

    fun refreshStats(id: String) {
        val context = appContext ?: return
        val server = find(id) ?: return
        scope.launch(Dispatchers.IO) {
            if (!Engine.isInstalled(context, id)) {
                updateServer(id) { it.copy(installed = false) }
                return@launch
            }
            val seed = Engine.readSeed(context, id)
            val bytes = Engine.worldBytes(context, id)
            val addons = if (server.isOnline || server.status == ServerStatus.STOPPED) Engine.listAddons(context, id) else server.addons
            updateServer(id) {
                it.copy(
                    installed = true,
                    seed = if (seed != 0L) seed else it.seed,
                    worldBytes = bytes,
                    addons = addons
                )
            }
        }
    }

    // ---------------------------------------------------------------- helpers

    fun find(id: String?): Server? = _state.value.servers.firstOrNull { it.id == id }

    fun refreshLanIp() {
        scope.launch(Dispatchers.IO) {
            val ip = lanAddress()
            _state.update { it.copy(lanIp = ip) }
        }
    }

    private fun lanAddress(): String {
        return try {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .firstOrNull { it.isSiteLocalAddress }?.hostAddress ?: "0.0.0.0"
        } catch (_: Exception) {
            "0.0.0.0"
        }
    }

    fun addressFor(server: Server): String =
        "${_state.value.lanIp}:${server.port}"

    fun formatBytes(bytes: Long): String = when {
        bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }

    private fun Boolean?.orFalse(): Boolean = this == true

    private fun stripAnsi(value: String): String =
        value.replace(Regex("\u001B\\[[;\\d]*m"), "")

    private fun extractTime(line: String): String? =
        Regex("""\[(\d{2}:\d{2}:\d{2})]""").find(line)?.groupValues?.getOrNull(1)

    private fun stripPrefix(line: String): String {
        var value = line
        listOf("Log:", "Info:", "Warning:", "Error:", "Warn:").forEach { prefix ->
            if (value.startsWith(prefix)) {
                value = value.removePrefix(prefix).trim()
                value = value.replace(Regex("""^\[\d{2}:\d{2}:\d{2}]\s*"""), "")
                return value
            }
        }
        return value
    }

    private fun appendLog(id: String, text: String, kind: Int = 0, echoTime: Boolean = false, rawTime: String? = null) {
        val entry = LogLine(rawTime ?: now(), text, kind)
        _state.update { st ->
            val list = (st.logs[id].orEmpty() + entry).takeLast(700)
            st.copy(logs = st.logs + (id to list))
        }
    }

    private fun now(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

    private fun seedFirstRun() {
        val server = Server(
            id = UUID.randomUUID().toString(),
            name = "First Light",
            worldName = "world",
            motd = "A world hosted from a phone",
            port = 25565,
            maxPlayers = 10,
            viewDistance = 8
        )
        _state.update {
            it.copy(
                servers = listOf(server),
                selectedId = server.id,
                logs = mapOf(
                    server.id to listOf(
                        LogLine(now(), "Lodestone is ready.", 1),
                        LogLine(now(), "The native engine installs when you boot this world.", 0),
                        LogLine(now(), "Minecraft Java 1.8 – 1.14.4 clients can connect.", 0)
                    )
                )
            )
        }
        save()
    }

    // ---------------------------------------------------------------- persistence

    private fun save() {
        if (!::prefs.isInitialized) return
        val st = _state.value
        val root = JSONObject()
        root.put("selectedId", st.selectedId ?: "")
        root.put("totalPlayMs", st.totalPlayMs)
        val arr = JSONArray()
        st.servers.forEach { arr.put(serverToJson(it)) }
        root.put("servers", arr)
        prefs.edit().putString("db", root.toString()).apply()
    }

    private fun load() {
        val raw = prefs.getString("db", null) ?: return
        try {
            val root = JSONObject(raw)
            val list = mutableListOf<Server>()
            val arr = root.optJSONArray("servers") ?: JSONArray()
            for (i in 0 until arr.length()) list += serverFromJson(arr.getJSONObject(i))
            val storedSelection = root.optString("selectedId")
            _state.value = AppState(
                servers = list,
                selectedId = if (storedSelection.isBlank()) list.firstOrNull()?.id else storedSelection,
                totalPlayMs = root.optLong("totalPlayMs", 0L)
            )
        } catch (_: Exception) {
            _state.value = AppState()
        }
    }

    private fun serverToJson(s: Server): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("name", s.name)
        put("worldName", s.worldName)
        put("motd", s.motd)
        put("port", s.port)
        put("maxPlayers", s.maxPlayers)
        put("viewDistance", s.viewDistance)
        put("onlineMode", s.onlineMode)
        put("whitelistEnabled", s.whitelistEnabled)
        put("stopWhenEmpty", s.stopWhenEmpty)
        put("seed", s.seed)
        put("worldBytes", s.worldBytes)
        put("createdAt", s.createdAt)
        put("whitelist", JSONArray(s.whitelist))
        put("backups", JSONArray().apply { s.backups.forEach { put(backupToJson(it)) } })
    }

    private fun serverFromJson(o: JSONObject): Server {
        val whitelist = mutableListOf<String>()
        o.optJSONArray("whitelist")?.let { arr ->
            for (i in 0 until arr.length()) whitelist += arr.optString(i)
        }
        val backups = mutableListOf<Backup>()
        o.optJSONArray("backups")?.let { arr ->
            for (i in 0 until arr.length()) backups += backupFromJson(arr.getJSONObject(i))
        }
        return Server(
            id = o.optString("id", UUID.randomUUID().toString()),
            name = o.optString("name", "World"),
            worldName = o.optString("worldName", "world"),
            motd = o.optString("motd", "A world hosted from a phone"),
            port = o.optInt("port", 25565),
            maxPlayers = o.optInt("maxPlayers", 10),
            viewDistance = o.optInt("viewDistance", 8),
            onlineMode = o.optBoolean("onlineMode", true),
            whitelistEnabled = o.optBoolean("whitelistEnabled", false),
            stopWhenEmpty = o.optBoolean("stopWhenEmpty", true),
            seed = o.optLong("seed", 0L),
            worldBytes = o.optLong("worldBytes", 0L),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            whitelist = whitelist,
            backups = backups,
            status = ServerStatus.STOPPED
        )
    }

    private fun backupToJson(b: Backup): JSONObject = JSONObject().apply {
        put("id", b.id)
        put("name", b.name)
        put("createdAt", b.createdAt)
        put("sizeBytes", b.sizeBytes)
        put("file", b.file)
    }

    private fun backupFromJson(o: JSONObject): Backup = Backup(
        id = o.optString("id"),
        name = o.optString("name"),
        createdAt = o.optLong("createdAt"),
        sizeBytes = o.optLong("sizeBytes"),
        file = o.optString("file")
    )
}
