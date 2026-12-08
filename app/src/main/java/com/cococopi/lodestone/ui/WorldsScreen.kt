package com.cococopi.lodestone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cococopi.lodestone.data.Repo
import com.cococopi.lodestone.model.AppState
import com.cococopi.lodestone.model.Server
import com.cococopi.lodestone.ui.theme.Ash
import com.cococopi.lodestone.ui.theme.Basalt
import com.cococopi.lodestone.ui.theme.BasaltDeep
import com.cococopi.lodestone.ui.theme.BasaltRaised
import com.cococopi.lodestone.ui.theme.Copper
import com.cococopi.lodestone.ui.theme.CopperBright
import com.cococopi.lodestone.ui.theme.Ember
import com.cococopi.lodestone.ui.theme.Field
import com.cococopi.lodestone.ui.theme.Line
import com.cococopi.lodestone.ui.theme.Parchment
import com.cococopi.lodestone.ui.theme.Rust
import com.cococopi.lodestone.ui.theme.Sage
import com.cococopi.lodestone.ui.theme.SpaceGrotesk

@Composable
fun WorldsScreen(
    state: AppState,
    onCreate: () -> Unit,
    onSettings: (Server) -> Unit,
    onDelete: (Server) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Mono("01 / WORLDS", color = Copper, weight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Your worlds",
                    color = Parchment,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    letterSpacing = (-0.6).sp
                )
            }
            LdButton("New world", onCreate, filled = true)
        }
        Spacer(Modifier.height(16.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(2.dp))
                .background(Line)
        ) {
            Box(Modifier.weight(1f).background(BasaltRaised)) {
                AggregateCell(label = "WORLDS", value = "${state.servers.size}", accent = Parchment)
            }
            Spacer(Modifier.width(1.dp))
            Box(Modifier.weight(1f).background(BasaltRaised)) {
                AggregateCell(
                    label = "LIVE",
                    value = "${state.servers.count { it.isOnline }}",
                    accent = Sage
                )
            }
            Spacer(Modifier.width(1.dp))
            Box(Modifier.weight(1f).background(BasaltRaised)) {
                AggregateCell(
                    label = "PLAYERS",
                    value = "${state.servers.sumOf { it.players.size }}",
                    accent = CopperBright
                )
            }
            Spacer(Modifier.width(1.dp))
            Box(Modifier.weight(1f).background(BasaltRaised)) {
                AggregateCell(
                    label = "PLAY TIME",
                    value = formatDuration(state.totalPlayMs),
                    accent = Ember
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        if (state.servers.isEmpty()) {
            EmptyState(
                title = "The forge is cold",
                body = "Create a world and Lodestone unpacks a native server engine on this device.",
                actionLabel = "Create a world",
                onAction = onCreate
            )
        }

        state.servers.forEachIndexed { index, server ->
            WorldSlab(
                index = index,
                server = server,
                selected = state.selectedId == server.id,
                lanIp = state.lanIp,
                onSelect = { Repo.select(server.id) },
                onSettings = { onSettings(server) },
                onDelete = { onDelete(server) }
            )
            Spacer(Modifier.height(10.dp))
        }

        CreateTile(onCreate)
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun WorldSlab(
    index: Int,
    server: Server,
    selected: Boolean,
    lanIp: String,
    onSelect: () -> Unit,
    onSettings: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val tint = statusColor(server)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(BasaltRaised.copy(alpha = if (selected) 1f else 0.86f))
            .border(
                1.dp,
                if (selected) Copper.copy(alpha = 0.62f) else Line,
                RoundedCornerShape(2.dp)
            )
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelect)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Mono(ordinal(index), color = if (selected) Copper else Ash, weight = FontWeight.Bold, size = 10.sp)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(tint)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        server.name,
                        color = Parchment,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (server.installed) {
                        Spacer(Modifier.width(8.dp))
                        MiniTag("INSTALLED", Sage)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Mono(
                    "${server.worldName}  ·  PORT ${server.port}  ·  ${server.players.size}/${server.maxPlayers}",
                    color = Ash,
                    size = 8.sp
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(server)
                Spacer(Modifier.height(6.dp))
                Mono(
                    if (server.isOnline) formatDuration(server.uptimeMs) else "—",
                    color = if (server.isOnline) Ember else Ash,
                    size = 8.sp
                )
            }
        }

        if (selected) {
            Hairline(color = Line)
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PowerRing(server, 128.dp) {
                        if (server.isOnline) Repo.stopServer(server.id) else Repo.startServer(server.id)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Row {
                            StatRow("UPTIME", if (server.isOnline) formatDuration(server.uptimeMs) else "—", Ember)
                            StatRow("PING", if (server.isOnline && server.pingMs > 0) "${server.pingMs}ms" else "—", CopperBright)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row {
                            StatRow("PLAYERS", "${server.players.size}/${server.maxPlayers}", Sage)
                            StatRow("WORLD", Repo.formatBytes(server.worldBytes), Parchment)
                        }
                        Spacer(Modifier.height(12.dp))
                        AddressBar(serverAddress(lanIp, server)) {
                            copyText(context, "Lodestone address", serverAddress(lanIp, server))
                            Repo.message("Address copied to clipboard")
                        }
                    }
                }

                val reason = server.stopReason
                if (reason != null) {
                    Spacer(Modifier.height(12.dp))
                    InlineNotice(reason, if (server.status == com.cococopi.lodestone.model.ServerStatus.CRASHED) Rust else Copper)
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LdButton("Settings", onSettings)
                    LdButton("Snapshot", { Repo.createBackup(server.id) }, accent = Ember)
                    if (server.isOnline) LdButton("Restart", { Repo.restartServer(server.id) }, accent = CopperBright)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LdButton(
                        if (server.isOnline) "Stop" else "Boot",
                        { if (server.isOnline) Repo.stopServer(server.id) else Repo.startServer(server.id) },
                        accent = if (server.isOnline) Rust else Sage,
                        enabled = !server.isBusy
                    )
                    LdButton("Delete", onDelete, accent = Rust)
                }
            }
        }
    }
}

@Composable
private fun CreateTile(onCreate: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .border(1.dp, Line, RoundedCornerShape(2.dp))
            .clickable(onClick = onCreate)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Copper.copy(alpha = 0.1f))
                .border(1.dp, Copper.copy(alpha = 0.4f), RoundedCornerShape(2.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = Copper, fontFamily = SpaceGrotesk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                "Forge another world",
                color = Parchment,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(2.dp))
            Mono("SEPARATE INSTANCE · OWN PORT · OWN SNAPSHOTS", color = Ash, size = 7.5.sp)
        }
        Spacer(Modifier.weight(1f))
        Mono("NEW", color = Copper, weight = FontWeight.Bold, size = 9.sp)
    }
}
