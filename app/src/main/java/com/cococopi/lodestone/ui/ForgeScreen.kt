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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cococopi.lodestone.data.Repo
import com.cococopi.lodestone.engine.Engine
import com.cococopi.lodestone.model.AppState
import com.cococopi.lodestone.model.Server
import com.cococopi.lodestone.ui.theme.Ash
import com.cococopi.lodestone.ui.theme.BasaltDeep
import com.cococopi.lodestone.ui.theme.Copper
import com.cococopi.lodestone.ui.theme.CopperBright
import com.cococopi.lodestone.ui.theme.Ember
import com.cococopi.lodestone.ui.theme.Field
import com.cococopi.lodestone.ui.theme.Line
import com.cococopi.lodestone.ui.theme.Parchment
import com.cococopi.lodestone.ui.theme.Sage
import com.cococopi.lodestone.ui.theme.SpaceGrotesk

@Composable
fun ForgeScreen(state: AppState, onSettings: (Server) -> Unit) {
    val server = state.selected
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Mono("03 / FORGE", color = Copper, weight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Engine & add-ons",
            color = Parchment,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            letterSpacing = (-0.6).sp
        )
        Spacer(Modifier.height(16.dp))

        if (server == null) {
            EmptyState(
                title = "No world selected",
                body = "Select a world first. The forge tunes one instance at a time."
            )
            Spacer(Modifier.height(22.dp))
            return@Column
        }

        LaunchedEffect(server.id, server.installed, server.isOnline) {
            if (server.installed && server.addons.isEmpty()) Repo.refreshAddons(server.id)
            Repo.refreshStats(server.id)
        }

        Panel(accent = Ember.copy(alpha = 0.4f)) {
            SectionHead("01", "Native engine", if (server.installed) "READY" else "NOT INSTALLED")
            Spacer(Modifier.height(12.dp))
            KeyRow("Engine", "${Engine.engineName} · C++ Minecraft server")
            KeyRow("Clients", "Minecraft Java ${Engine.clientRange}")
            KeyRow("Architecture", "arm64-v8a (ships inside the APK)")
            KeyRow("Isolation", "Runs as a child process from the read-only native library directory")
            if (!server.installed) {
                Spacer(Modifier.height(10.dp))
                InlineNotice("The engine payload unpacks on the first boot (about 10 MB).")
                Spacer(Modifier.height(10.dp))
                LdButton("Boot to install", { Repo.startServer(server.id) }, filled = true)
            }
        }

        Spacer(Modifier.height(14.dp))

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Mono("02", color = Copper, weight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(
                    "World settings",
                    color = Parchment,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.weight(1f)
                )
                LdButton("Edit", { onSettings(server) })
            }
            Spacer(Modifier.height(8.dp))
            KeyRow("MOTD", server.motd)
            KeyRow("Port", server.port.toString(), accent = CopperBright)
            KeyRow("Max players", server.maxPlayers.toString())
            KeyRow("View distance", "${server.viewDistance} chunks")
            KeyRow("Authentication", if (server.onlineMode) "Mojang / Microsoft account check" else "Offline mode (no account check)", accent = if (server.onlineMode) Parchment else Ember)
            KeyRow("Whitelist", if (server.whitelistEnabled) "${server.whitelist.size} names" else "Disabled", accent = if (server.whitelistEnabled) Sage else Ash)
            KeyRow("Empty-server stop", if (server.stopWhenEmpty) "After 10 minutes" else "Never")
            Spacer(Modifier.height(4.dp))
            Text(
                "Settings marked as engine-level are rewritten on the next boot.",
                color = Ash,
                fontFamily = SpaceGrotesk,
                fontSize = 10.5.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        Panel {
            SectionHead("03", "Add-ons", "${server.addons.count { it.enabled }} ACTIVE")
            Spacer(Modifier.height(12.dp))
            if (server.addons.isEmpty()) {
                Text(
                    if (server.installed)
                        "Reading the plugin folder from disk…"
                    else
                        "Boot the world once so the engine unpacks its plugin folder.",
                    color = Ash,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            } else {
                server.addons.forEachIndexed { index, addon ->
                    if (index > 0) {
                        Spacer(Modifier.height(12.dp))
                        Hairline(color = Line.copy(alpha = 0.7f))
                        Spacer(Modifier.height(12.dp))
                    }
                    ToggleRow(
                        title = addonTitle(addon.folder),
                        subtitle = addon.blurb,
                        checked = addon.enabled,
                        onCheckedChange = { Repo.setAddonEnabled(server.id, addon, it) },
                        accent = if (addon.folder == "Core") Sage else Copper
                    )
                }
                Spacer(Modifier.height(12.dp))
                InlineNotice("Add-on changes are written to settings.ini and take effect after a restart.", Copper)
            }
        }

        Spacer(Modifier.height(14.dp))

        Panel {
            SectionHead("04", "Runtime facts")
            Spacer(Modifier.height(10.dp))
            KeyRow("Protocol", "Server List Ping answered by the engine on 127.0.0.1")
            KeyRow("Console", "stdout / stdin attached to this app")
            KeyRow("Snapshots", "World, nether, end, settings, ranks and whitelist")
            KeyRow("License", "Cuberite is GPLv3; source lives upstream at cuberite.org")
            KeyRow("Status", if (server.isOnline) "Hosting now on port ${server.port}" else statusWord(server), accent = if (server.isOnline) Sage else Ash)
        }

        Spacer(Modifier.height(22.dp))
    }
}
