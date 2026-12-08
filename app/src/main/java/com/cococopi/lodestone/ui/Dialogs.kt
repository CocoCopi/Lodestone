package com.cococopi.lodestone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cococopi.lodestone.data.Repo
import com.cococopi.lodestone.model.Server
import com.cococopi.lodestone.ui.theme.Ash
import com.cococopi.lodestone.ui.theme.Basalt
import com.cococopi.lodestone.ui.theme.BasaltRaised
import com.cococopi.lodestone.ui.theme.Copper
import com.cococopi.lodestone.ui.theme.CopperBright
import com.cococopi.lodestone.ui.theme.JetBrainsMono
import com.cococopi.lodestone.ui.theme.Line
import com.cococopi.lodestone.ui.theme.Parchment
import com.cococopi.lodestone.ui.theme.Rust
import com.cococopi.lodestone.ui.theme.Sage
import com.cococopi.lodestone.ui.theme.SpaceGrotesk

@Composable
fun LdDialog(
    kicker: String,
    title: String,
    onDismiss: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(BasaltRaised)
                .border(1.dp, Copper.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Mono(kicker.uppercase(), color = Copper, weight = FontWeight.Bold, size = 8.sp)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        title,
                        color = Parchment,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 23.sp
                    )
                }
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .border(1.dp, Line, RoundedCornerShape(2.dp))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("×", color = Ash, fontFamily = SpaceGrotesk, fontSize = 18.sp)
                }
            }
            Hairline(color = Line)
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                content = content
            )
            Hairline(color = Line)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = actions
            )
        }
    }
}

@Composable
fun CreateWorldDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, worldName: String, motd: String, maxPlayers: Int, viewDistance: Int, onlineMode: Boolean, stopWhenEmpty: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var worldName by remember { mutableStateOf("world") }
    var motd by remember { mutableStateOf("A world hosted from a phone") }
    var maxPlayers by remember { mutableStateOf(10) }
    var viewDistance by remember { mutableStateOf(8) }
    var onlineMode by remember { mutableStateOf(true) }
    var stopWhenEmpty by remember { mutableStateOf(true) }

    LdDialog(
        kicker = "New instance",
        title = "Forge a world",
        onDismiss = onDismiss,
        actions = {
            LdButton("Cancel", onDismiss)
            LdButton("Create world", {
                onCreate(name, worldName, motd, maxPlayers, viewDistance, onlineMode, stopWhenEmpty)
                onDismiss()
            }, filled = true)
        }
    ) {
        LdField("Display name", name, { name = it }, placeholder = "e.g. Basalt Keep")
        Spacer(Modifier.height(12.dp))
        LdField("World folder", worldName, { worldName = it }, mono = true, placeholder = "world")
        Spacer(Modifier.height(12.dp))
        LdField("MOTD", motd, { motd = it }, placeholder = "Message shown in the server list")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stepper("Max players", maxPlayers, { maxPlayers = it }, Modifier.weight(1f), 1, 50)
            Stepper("View distance", viewDistance, { viewDistance = it }, Modifier.weight(1f), 2, 16)
        }
        Spacer(Modifier.height(16.dp))
        ToggleRow(
            "Online-mode authentication",
            "Checks players against Mojang / Microsoft sessions. Turn off only for a private LAN.",
            onlineMode,
            { onlineMode = it }
        )
        Spacer(Modifier.height(10.dp))
        ToggleRow(
            "Stop when empty",
            "Shuts the engine down after 10 minutes with no players.",
            stopWhenEmpty,
            { stopWhenEmpty = it },
            accent = Sage
        )
        Spacer(Modifier.height(14.dp))
        InlineNotice("Each world gets its own instance folder, port and engine process.")
    }
}

@Composable
fun SettingsDialog(server: Server, onDismiss: () -> Unit) {
    var name by remember(server.id) { mutableStateOf(server.name) }
    var motd by remember(server.id) { mutableStateOf(server.motd) }
    var maxPlayers by remember(server.id) { mutableStateOf(server.maxPlayers) }
    var viewDistance by remember(server.id) { mutableStateOf(server.viewDistance) }
    var port by remember(server.id) { mutableStateOf(server.port.toString()) }
    var onlineMode by remember(server.id) { mutableStateOf(server.onlineMode) }
    var whitelistEnabled by remember(server.id) { mutableStateOf(server.whitelistEnabled) }
    var stopWhenEmpty by remember(server.id) { mutableStateOf(server.stopWhenEmpty) }
    var whitelist by remember(server.id) { mutableStateOf(server.whitelist.joinToString(", ")) }

    LdDialog(
        kicker = "Instance settings",
        title = server.name,
        onDismiss = onDismiss,
        actions = {
            LdButton("Cancel", onDismiss)
            LdButton("Save", {
                val parsedPort = port.toIntOrNull()?.coerceIn(1024, 65535) ?: server.port
                val names = whitelist.split(',', '\n', ' ').map { it.trim() }.filter { it.isNotEmpty() }
                Repo.saveSettings(
                    id = server.id,
                    name = name,
                    motd = motd,
                    maxPlayers = maxPlayers,
                    viewDistance = viewDistance,
                    port = parsedPort,
                    onlineMode = onlineMode,
                    whitelistEnabled = whitelistEnabled,
                    stopWhenEmpty = stopWhenEmpty
                )
                Repo.setWhitelist(server.id, names, whitelistEnabled)
                onDismiss()
            }, filled = true)
        }
    ) {
        LdField("Display name", name, { name = it })
        Spacer(Modifier.height(12.dp))
        LdField("MOTD", motd, { motd = it })
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stepper("Max players", maxPlayers, { maxPlayers = it }, Modifier.weight(1f), 1, 50)
            Stepper("View distance", viewDistance, { viewDistance = it }, Modifier.weight(1f), 2, 16)
        }
        Spacer(Modifier.height(12.dp))
        LdField("Port", port, { value -> port = value.filter { it.isDigit() }.take(5) }, mono = true, numeric = true)
        Spacer(Modifier.height(16.dp))
        ToggleRow(
            "Online-mode authentication",
            "Players must own a genuine account when enabled.",
            onlineMode,
            { onlineMode = it }
        )
        Spacer(Modifier.height(10.dp))
        ToggleRow(
            "Whitelist",
            "Only the names below may join once enabled.",
            whitelistEnabled,
            { whitelistEnabled = it },
            accent = CopperBright
        )
        if (whitelistEnabled) {
            Spacer(Modifier.height(10.dp))
            LdField(
                "Whitelisted names",
                whitelist,
                { whitelist = it },
                placeholder = "Notch, Steve",
                mono = true
            )
        }
        Spacer(Modifier.height(10.dp))
        ToggleRow(
            "Stop when empty",
            "Shuts the engine down after 10 minutes with nobody playing.",
            stopWhenEmpty,
            { stopWhenEmpty = it },
            accent = Sage
        )
        Spacer(Modifier.height(14.dp))
        InlineNotice("The port, MOTD, authentication and plugin toggles are rewritten into settings.ini. Restart a live world to apply them.", Rust)
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    destructive: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    LdDialog(
        kicker = if (destructive) "Irreversible" else "Confirm",
        title = title,
        onDismiss = onDismiss,
        actions = {
            LdButton("Cancel", onDismiss)
            LdButton(confirmLabel, {
                onConfirm()
                onDismiss()
            }, accent = if (destructive) Rust else Copper, filled = true)
        }
    ) {
        Text(
            body,
            color = Ash,
            fontFamily = SpaceGrotesk,
            fontSize = 12.5.sp,
            lineHeight = 18.sp
        )
    }
}

@Composable
fun ShareAddressDialog(address: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    LdDialog(
        kicker = "Lan beacon",
        title = "Share this world",
        onDismiss = onDismiss,
        actions = {
            LdButton("Close", onDismiss)
            LdButton("Copy address", {
                copyText(context, "Lodestone address", address)
                Repo.message("Address copied to clipboard")
                onDismiss()
            }, filled = true)
        }
    ) {
        Text(
            "Minecraft Java players on the same network can add this server:",
            color = Ash,
            fontFamily = SpaceGrotesk,
            fontSize = 12.5.sp,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(2.dp))
                .background(com.cococopi.lodestone.ui.theme.Field)
                .border(1.dp, Copper.copy(alpha = 0.4f), RoundedCornerShape(2.dp))
                .padding(14.dp)
        ) {
            Text(
                address,
                color = CopperBright,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "For connections from outside your Wi-Fi, forward this port on the router that serves this phone.",
            color = Ash,
            fontFamily = SpaceGrotesk,
            fontSize = 11.5.sp,
            lineHeight = 17.sp
        )
    }
}
