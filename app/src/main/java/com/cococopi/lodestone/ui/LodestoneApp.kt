package com.cococopi.lodestone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cococopi.lodestone.data.Repo
import com.cococopi.lodestone.model.AppState
import com.cococopi.lodestone.ui.theme.Ash
import com.cococopi.lodestone.ui.theme.Basalt
import com.cococopi.lodestone.ui.theme.BasaltDeep
import com.cococopi.lodestone.ui.theme.BasaltRaised
import com.cococopi.lodestone.ui.theme.Copper
import com.cococopi.lodestone.ui.theme.CopperBright
import com.cococopi.lodestone.ui.theme.Line
import com.cococopi.lodestone.ui.theme.Parchment
import com.cococopi.lodestone.ui.theme.Sage
import com.cococopi.lodestone.ui.theme.SpaceGrotesk

private val tabs = listOf("WORLDS" to "01", "LIVE" to "02", "FORGE" to "03", "VAULT" to "04")

@Composable
fun LodestoneApp() {
    val state by Repo.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableStateOf(0) }
    var createOpen by remember { mutableStateOf(false) }
    var settingsId by remember { mutableStateOf<String?>(null) }
    var deleteId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        Repo.messages.collect { snackbar.showSnackbar(it) }
    }

    LodestoneBackdrop {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            BrandBar(state)
            TabRail(selected = tab, onSelect = { tab = it })
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> WorldsScreen(
                        state = state,
                        onCreate = { createOpen = true },
                        onSettings = { settingsId = it.id },
                        onDelete = { deleteId = it.id }
                    )
                    1 -> LiveScreen(state)
                    2 -> ForgeScreen(state) { settingsId = it.id }
                    else -> VaultScreen(state)
                }
            }
        }
        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = BasaltRaised,
                contentColor = Parchment,
                actionColor = Copper,
                shape = RoundedCornerShape(2.dp)
            )
        }
    }

    if (createOpen) {
        CreateWorldDialog(
            onDismiss = { createOpen = false },
            onCreate = { name, worldName, motd, maxPlayers, viewDistance, onlineMode, stopWhenEmpty ->
                Repo.createServer(
                    name = name,
                    worldName = worldName,
                    motd = motd,
                    maxPlayers = maxPlayers,
                    viewDistance = viewDistance,
                    onlineMode = onlineMode,
                    stopWhenEmpty = stopWhenEmpty
                )
                tab = 0
            }
        )
    }

    settingsId?.let { id ->
        val server = state.servers.firstOrNull { it.id == id }
        if (server != null) {
            SettingsDialog(server = server, onDismiss = { settingsId = null })
        }
    }

    deleteId?.let { id ->
        val server = state.servers.firstOrNull { it.id == id }
        if (server != null) {
            ConfirmDialog(
                title = "Delete ${server.name}?",
                body = "The instance folder, all worlds and every snapshot for this server are removed from the device.",
                confirmLabel = "Delete world",
                destructive = true,
                onDismiss = { deleteId = null }
            ) {
                Repo.deleteServer(id)
            }
        }
    }
}

@Composable
private fun BrandBar(state: AppState) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(22.dp)
                    .rotate(45f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Copper),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .rotate(-45f)
                        .clip(RoundedCornerShape(1.dp))
                        .background(BasaltDeep)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "LODESTONE",
                    color = Parchment,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    letterSpacing = 5.sp
                )
                Spacer(Modifier.height(2.dp))
                Mono("NATIVE WORLD ENGINE · v2.0", color = Ash, size = 7.5.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (state.servers.any { it.isOnline }) Sage else Ash)
                    )
                    Spacer(Modifier.width(6.dp))
                    Mono(
                        if (state.servers.any { it.isOnline }) "HOSTING" else "IDLE",
                        color = if (state.servers.any { it.isOnline }) Sage else Ash,
                        weight = FontWeight.Bold,
                        size = 8.sp
                    )
                }
                Spacer(Modifier.height(4.dp))
                Mono(state.lanIp, color = CopperBright, size = 8.sp)
            }
        }
        Hairline(color = Line.copy(alpha = 0.8f))
    }
}

@Composable
private fun TabRail(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(BasaltDeep.copy(alpha = 0.55f))
    ) {
        tabs.forEachIndexed { index, (label, number) ->
            val active = index == selected
            Column(
                Modifier
                    .weight(1f)
                    .clickable { onSelect(index) }
                    .background(if (active) BasaltRaised else Color.Transparent)
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .width(if (active) 26.dp else 0.dp)
                        .height(2.dp)
                        .background(Copper)
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    label,
                    color = if (active) Parchment else Ash,
                    fontFamily = SpaceGrotesk,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(2.dp))
                Mono(number, color = if (active) Copper else Ash.copy(alpha = 0.55f), size = 7.sp)
            }
        }
    }
    Hairline(color = Line.copy(alpha = 0.8f))
}
