package com.cococopi.lodestone.engine

import android.content.Context
import com.cococopi.lodestone.model.Addon
import com.cococopi.lodestone.model.Backup
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Runs Cuberite, a native Minecraft-compatible server, as a real child process.
 *
 * The executable ships inside the APK as an ARM64 JNI library, which Android
 * extracts to the read-only nativeLibraryDir. Android 10+ forbids executing
 * binaries from app-writable storage, but nativeLibraryDir is executable, so
 * the world data lives in internal storage while the engine runs from there.
 */
object Engine {

    private const val BINARY = "libcuberite.so"
    private val processes = ConcurrentHashMap<String, Process>()
    private val writers = ConcurrentHashMap<String, java.io.BufferedWriter>()

    val clientRange = "1.8 – 1.14.4"
    val engineName = "Cuberite"

    private val addonBlurbs = mapOf(
        "Core" to "Commands, ranks, MOTD and the essential server behaviour",
        "ChatLog" to "Writes chat and command history to disk",
        "Debuggers" to "Developer tools for inspecting the server at runtime",
        "DumpInfo" to "Dumps the plugin API surface to files",
        "NetworkTest" to "Loopback network diagnostics",
        "HookNotify" to "Prints plugin hook activity to the console",
        "ProtectionAreas" to "Region protection and build permissions",
        "APIDump" to "Generates the plugin API reference",
        "TestLuaRocks" to "LuaRocks integration plugin"
    )

    fun instanceDir(context: Context, serverId: String): File =
        File(context.filesDir, "instances/$serverId")

    fun backupDir(context: Context, serverId: String): File =
        File(context.filesDir, "backups/$serverId")

    fun isInstalled(context: Context, serverId: String): Boolean =
        File(instanceDir(context, serverId), "settings.ini").exists()

    fun binaryPath(context: Context): File =
        File(context.applicationInfo.nativeLibraryDir, BINARY)

    fun isRunning(serverId: String): Boolean {
        val process = processes[serverId] ?: return false
        return process.isAlive
    }

    /** Extract the engine payload and write the first settings.ini. */
    fun install(context: Context, serverId: String, motd: String, maxPlayers: Int, port: Int, viewDistance: Int, onlineMode: Boolean) {
        val dir = instanceDir(context, serverId)
        dir.mkdirs()
        if (!File(dir, "settings.ini").exists()) {
            context.assets.open("server.zip").use { extractZip(it, dir) }
        }
        writeSettings(context, serverId, motd, maxPlayers, port, viewDistance, onlineMode)
        listAddons(context, serverId)
    }

    fun start(
        context: Context,
        serverId: String,
        motd: String,
        maxPlayers: Int,
        port: Int,
        viewDistance: Int,
        onlineMode: Boolean,
        onLine: (String) -> Unit,
        onExit: (Int) -> Unit
    ): Process {
        install(context, serverId, motd, maxPlayers, port, viewDistance, onlineMode)
        val binary = binaryPath(context)
        if (!binary.exists()) {
            throw IllegalStateException("Engine binary missing for ${android.os.Build.SUPPORTED_ABIS.joinToString()}.")
        }
        val dir = instanceDir(context, serverId)
        val process = ProcessBuilder(binary.absolutePath)
            .directory(dir)
            .redirectErrorStream(true)
            .start()
        processes[serverId] = process
        writers[serverId] = process.outputStream.bufferedWriter()

        Thread {
            try {
                process.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach(onLine)
                }
            } catch (_: Exception) {
            }
        }.apply { isDaemon = true; name = "engine-out-$serverId" }.start()

        Thread {
            val code = try {
                process.waitFor()
            } catch (_: Exception) {
                -1
            }
            processes.remove(serverId)
            writers.remove(serverId)
            onExit(code)
        }.apply { isDaemon = true; name = "engine-wait-$serverId" }.start()

        return process
    }

    fun sendCommand(serverId: String, command: String): Boolean {
        val writer = writers[serverId] ?: return false
        return try {
            writer.write(command.removePrefix("/"))
            writer.newLine()
            writer.flush()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun stop(serverId: String) {
        val process = processes[serverId]
        val writer = writers[serverId]
        try {
            if (writer != null) {
                writer.write("stop")
                writer.newLine()
                writer.flush()
            } else {
                process?.destroy()
            }
        } catch (_: Exception) {
            process?.destroy()
        }
        Thread {
            try {
                if (process != null && !process.waitFor(12, java.util.concurrent.TimeUnit.SECONDS)) {
                    process.destroy()
                }
            } catch (_: Exception) {
            }
        }.apply { isDaemon = true }.start()
    }

    fun kill(serverId: String) {
        processes[serverId]?.destroy()
        processes.remove(serverId)
        writers.remove(serverId)
    }

    fun deleteInstance(context: Context, serverId: String) {
        kill(serverId)
        instanceDir(context, serverId).deleteRecursively()
        backupDir(context, serverId).deleteRecursively()
    }

    // ------------------------------------------------------------------ settings

    fun writeSettings(
        context: Context,
        serverId: String,
        motd: String,
        maxPlayers: Int,
        port: Int,
        viewDistance: Int,
        onlineMode: Boolean
    ) {
        val dir = instanceDir(context, serverId)
        dir.mkdirs()
        val template = context.assets.open("settings.template.ini").bufferedReader().use { it.readText() }
        var text = template
        text = patch(text, "Server", "Description", sanitize(motd))
        text = patch(text, "Server", "MaxPlayers", maxPlayers.toString())
        text = patch(text, "Server", "Ports", port.toString())
        text = patch(text, "Server", "DefaultViewDistance", viewDistance.toString())
        text = patch(text, "Authentication", "Authenticate", if (onlineMode) "1" else "0")

        val existing = File(dir, "settings.ini")
        val enabled = if (existing.exists()) readPluginToggles(existing.readText()) else defaultToggles()
        val folders = File(dir, "Plugins").listFiles()?.filter { it.isDirectory }?.map { it.name }.orEmpty()
        folders.forEach { folder ->
            val on = enabled[folder] ?: (folder == "Core" || folder == "ChatLog")
            text = patch(text, "Plugins", folder, if (on) "1" else "0")
        }
        File(dir, "settings.ini").writeText(text)
        File(dir, "motd.txt").writeText(sanitize(motd))
        File(dir, "webadmin.ini").writeText(
            context.assets.open("webadmin.template.ini").bufferedReader().use { it.readText() }
        )
    }

    private fun defaultToggles(): Map<String, Boolean> =
        mapOf("Core" to true, "ChatLog" to true)

    private fun readPluginToggles(text: String): Map<String, Boolean> {
        val result = mutableMapOf<String, Boolean>()
        var section = ""
        text.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length - 1)
                return@forEach
            }
            if (section == "Plugins" && line.contains("=")) {
                val key = line.substringBefore("=").trim()
                val value = line.substringAfter("=").trim()
                result[key] = value == "1" || value.equals("true", true)
            }
        }
        return result
    }

    private fun patch(text: String, section: String, key: String, value: String): String {
        val lines = text.lines().toMutableList()
        var current = ""
        var sectionStart = -1
        for (index in lines.indices) {
            val line = lines[index].trim()
            if (line.startsWith("[") && line.endsWith("]")) {
                current = line.substring(1, line.length - 1)
                if (current == section) sectionStart = index
                continue
            }
            if (current == section && line.startsWith("$key=")) {
                lines[index] = "$key=$value"
                return lines.joinToString("\n")
            }
        }
        if (sectionStart >= 0) {
            lines.add(sectionStart + 1, "$key=$value")
        } else {
            lines.add("[$section]")
            lines.add("$key=$value")
        }
        return lines.joinToString("\n")
    }

    private fun sanitize(value: String): String =
        value.replace("\n", " ").replace("\r", " ").trim()

    // ------------------------------------------------------------------ addons

    fun listAddons(context: Context, serverId: String): List<Addon> {
        val dir = instanceDir(context, serverId)
        val settings = File(dir, "settings.ini")
        val toggles = if (settings.exists()) readPluginToggles(settings.readText()) else defaultToggles()
        val folders = File(dir, "Plugins").listFiles()
            ?.filter { it.isDirectory }
            ?.map { it.name }
            ?.sortedWith(compareBy({ it != "Core" }, { it != "ChatLog" }, { it }))
            .orEmpty()
        return folders.map { folder ->
            Addon(
                folder = folder,
                name = if (folder.length > 2) folder else folder,
                blurb = addonBlurbs[folder] ?: "Server plugin",
                enabled = toggles[folder] ?: false
            )
        }
    }

    fun setAddonEnabled(context: Context, serverId: String, folder: String, enabled: Boolean) {
        val file = File(instanceDir(context, serverId), "settings.ini")
        if (!file.exists()) return
        file.writeText(patch(file.readText(), "Plugins", folder, if (enabled) "1" else "0"))
    }

    // ------------------------------------------------------------------ data

    fun readSeed(context: Context, serverId: String): Long {
        val file = File(instanceDir(context, serverId), "world/world.ini")
        if (!file.exists()) return 0L
        file.useLines { lines ->
            var inSeed = false
            lines.forEach { raw ->
                val line = raw.trim()
                if (line.startsWith("[")) inSeed = line == "[Seed]"
                if (inSeed && line.startsWith("Seed=")) {
                    return line.substringAfter("=").trim().toLongOrNull() ?: 0L
                }
            }
        }
        return 0L
    }

    fun worldBytes(context: Context, serverId: String): Long {
        val dir = instanceDir(context, serverId)
        return listOf("world", "world_nether", "world_the_end")
            .map { File(dir, it) }
            .filter { it.exists() }
            .sumOf { sizeOf(it) }
    }

    fun instanceBytes(context: Context, serverId: String): Long {
        val dir = instanceDir(context, serverId)
        return if (dir.exists()) sizeOf(dir) else 0L
    }

    private fun sizeOf(file: File): Long {
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { sizeOf(it) } ?: 0L
    }

    // ------------------------------------------------------------------ backups

    fun createBackup(context: Context, serverId: String, name: String): Backup {
        val dir = instanceDir(context, serverId)
        val backupDir = backupDir(context, serverId).apply { mkdirs() }
        val file = File(backupDir, "backup-${System.currentTimeMillis()}.zip")
        var bytes = 0L
        ZipOutputStream(BufferedOutputStream(FileOutputStream(file))).use { zip ->
            val roots = listOf("world", "world_nether", "world_the_end")
            val extras = listOf("settings.ini", "motd.txt", "whitelist.sqlite", "Ranks.sqlite", "banlist.sqlite")
            roots.forEach { root ->
                val rootFile = File(dir, root)
                if (rootFile.exists()) {
                    rootFile.walkTopDown().filter { it.isFile }.forEach { entry ->
                        val path = entry.relativeTo(dir).invariantSeparatorsPath
                        zip.putNextEntry(ZipEntry(path))
                        entry.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                        bytes += entry.length()
                    }
                }
            }
            extras.forEach { extra ->
                val entry = File(dir, extra)
                if (entry.exists() && entry.isFile) {
                    zip.putNextEntry(ZipEntry(extra))
                    entry.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    bytes += entry.length()
                }
            }
        }
        return Backup(
            name = name,
            sizeBytes = bytes,
            file = file.absolutePath
        )
    }

    fun restoreBackup(context: Context, serverId: String, backup: Backup): Boolean {
        val file = File(backup.file)
        if (!file.exists()) return false
        if (isRunning(serverId)) return false
        val dir = instanceDir(context, serverId)
        listOf("world", "world_nether", "world_the_end").forEach {
            File(dir, it).deleteRecursively()
        }
        file.inputStream().use { extractZip(it, dir) }
        return true
    }

    fun deleteBackup(backup: Backup): Boolean = File(backup.file).delete()

    // ------------------------------------------------------------------ zip

    private fun extractZip(input: InputStream, target: File) {
        val canonicalTarget = target.canonicalFile
        ZipInputStream(BufferedInputStream(input)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val outFile = File(canonicalTarget, entry.name).canonicalFile
                if (!outFile.path.startsWith(canonicalTarget.path + File.separator)) {
                    throw IllegalStateException("Blocked zip entry outside instance: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().use { zip.copyTo(it) }
                }
                zip.closeEntry()
            }
        }
    }
}
