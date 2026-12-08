package com.cococopi.lodestone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cococopi.lodestone.data.Repo
import com.cococopi.lodestone.model.AppState
import com.cococopi.lodestone.ui.theme.Ash
import com.cococopi.lodestone.ui.theme.BasaltDeep
import com.cococopi.lodestone.ui.theme.Copper
import com.cococopi.lodestone.ui.theme.CopperBright
import com.cococopi.lodestone.ui.theme.Ember
import com.cococopi.lodestone.ui.theme.Field
import com.cococopi.lodestone.ui.theme.JetBrainsMono
import com.cococopi.lodestone.ui.theme.Line
import com.cococopi.lodestone.ui.theme.Parchment
import com.cococopi.lodestone.ui.theme.Sage
import com.cococopi.lodestone.ui.theme.SpaceGrotesk

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveScreen(state: AppState) {
    val server = state.selected
    val context = LocalContext.current
    var input by remember(server?.id) { mutableStateOf("") }
    val scroll = rememberScrollState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Mono("02 / LIVE", color = Copper, weight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            if (server == null) "Live cockpit" else server.name,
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
                body = "Pick a world in the WORLDS tab to watch its telemetry and console."
            )
            Spacer(Modifier.height(22.dp))
            return@Column
        }

        val logs = state.logs[server.id].orEmpty()

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(2.dp))
                .background(BasaltDeep)
                .border(1.dp, Line, RoundedCornerShape(2.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PowerRing(server, 118.dp) {
                if (server.isOnline) Repo.stopServer(server.id) else Repo.startServer(server.id)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row {
                    StatRow("UPTIME", if (server.isOnline) formatDuration(server.uptimeMs) else "—", Ember)
                    StatRow("PING", if (server.isOnline && server.pingMs > 0) "${server.pingMs} ms" else "—", CopperBright)
                }
                Spacer(Modifier.height(12.dp))
                Row {
                    StatRow("PLAYERS", "${server.players.size}/${server.maxPlayers}", Sage)
                    StatRow("CLIENTS", "1.8–1.14.4", Parchment)
                }
                Spacer(Modifier.height(10.dp))
                Mono("ENGINE · CUBERITE / ARM64", color = Ash, size = 7.5.sp)
            }
        }

        Spacer(Modifier.height(14.dp))

        Panel(accent = Copper.copy(alpha = 0.4f)) {
            SectionHead("01", "LAN beacon", "SHARE")
            Spacer(Modifier.height(10.dp))
            AddressBar(serverAddress(state.lanIp, server)) {
                copyText(context, "Lodestone address", serverAddress(state.lanIp, server))
                Repo.message("Address copied to clipboard")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Friends on the same Wi-Fi can join now. For the open internet, forward port ${server.port} on your router to this device.",
                color = Ash,
                fontFamily = SpaceGrotesk,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        Panel {
            SectionHead("02", "Player roster", "${server.players.size} CONNECTED")
            Spacer(Modifier.height(10.dp))
            if (server.players.isEmpty()) {
                Text(
                    "Nobody is inside the world right now.",
                    color = Ash,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    server.players.forEach { PlayerChip(it.name) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "The console runs as the server operator. Use op <name>, kick <name> or whitelist add <name>.",
                color = Ash,
                fontFamily = SpaceGrotesk,
                fontSize = 10.5.sp,
                lineHeight = 15.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(2.dp))
                .background(BasaltDeep)
                .border(1.dp, Line, RoundedCornerShape(2.dp))
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Field)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Mono("03 / ENGINE CONSOLE", color = Copper, weight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Mono("${logs.size} LINES", color = Ash, size = 7.5.sp)
            }
            if (logs.isEmpty()) {
                Text(
                    "The console is empty. Boot the world to stream engine output.",
                    color = Ash,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(14.dp)
                )
                Spacer(Modifier.height(4.dp))
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(logs.size) {
                    listState.animateScrollToItem(logs.size - 1)
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 300.dp)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    items(logs) { line ->
                        ChatLine(line.time, line.text, line.kind)
                    }
                }
            }
            Hairline(color = Line)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text("›", color = Copper, fontFamily = JetBrainsMono, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Parchment,
                        fontFamily = JetBrainsMono,
                        fontSize = 12.sp
                    ),
                    cursorBrush = SolidColor(Copper),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        Repo.sendCommand(server.id, input)
                        input = ""
                    }),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box {
                            if (input.isEmpty()) {
                                Text(
                                    "say hello, or /help",
                                    color = Ash.copy(alpha = 0.55f),
                                    fontFamily = JetBrainsMono,
                                    fontSize = 12.sp
                                )
                            }
                            inner()
                        }
                    }
                )
                Spacer(Modifier.width(8.dp))
                LdButton(
                    "Send",
                    {
                        Repo.sendCommand(server.id, input)
                        input = ""
                    },
                    filled = true,
                    enabled = !server.isBusy
                )
            }
        }

        Spacer(Modifier.height(22.dp))
    }
}
