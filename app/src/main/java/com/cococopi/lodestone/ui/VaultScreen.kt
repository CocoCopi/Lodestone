package com.cococopi.lodestone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cococopi.lodestone.data.Repo
import com.cococopi.lodestone.model.AppState
import com.cococopi.lodestone.model.Backup
import com.cococopi.lodestone.model.Server
import com.cococopi.lodestone.ui.theme.Ash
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
fun VaultScreen(state: AppState) {
    val server = state.selected
    var restoreTarget by remember { mutableStateOf<Backup?>(null) }
    var deleteTarget by remember { mutableStateOf<Backup?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Mono("04 / VAULT", color = Copper, weight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Snapshots",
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
                body = "Select a world to inspect its snapshots and on-disk footprint."
            )
            Spacer(Modifier.height(22.dp))
            return@Column
        }

        val backupBytes = server.backups.sumOf { it.sizeBytes }

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(2.dp))
                .background(Line)
        ) {
            Box(Modifier.weight(1f).background(BasaltRaised)) {
                AggregateCell(label = "WORLD DATA", value = Repo.formatBytes(server.worldBytes), accent = Parchment)
            }
            Spacer(Modifier.width(1.dp))
            Box(Modifier.weight(1f).background(BasaltRaised)) {
                AggregateCell(label = "SNAPSHOTS", value = "${server.backups.size}", accent = CopperBright)
            }
            Spacer(Modifier.width(1.dp))
            Box(Modifier.weight(1f).background(BasaltRaised)) {
                AggregateCell(label = "ARCHIVE", value = Repo.formatBytes(backupBytes), accent = Ember)
            }
        }

        Spacer(Modifier.height(14.dp))

        Panel(accent = Copper.copy(alpha = 0.4f)) {
            SectionHead("01", "Capture", "ZIP ON DEVICE")
            Spacer(Modifier.height(10.dp))
            Text(
                "A snapshot packs the overworld, nether, end, settings, ranks and whitelist into one archive inside app storage.",
                color = Ash,
                fontFamily = SpaceGrotesk,
                fontSize = 11.5.sp,
                lineHeight = 17.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LdButton(
                    "Create snapshot",
                    { Repo.createBackup(server.id) },
                    filled = true,
                    enabled = !server.isBusy
                )
                LdButton("Reveal size", { Repo.refreshStats(server.id) })
            }
            Spacer(Modifier.height(10.dp))
            KeyRow("Seed", if (server.seed != 0L) server.seed.toString() else "Generated on first boot", accent = CopperBright)
            KeyRow("Restore rule", "Stop the world first; the engine refuses live restores")
        }

        Spacer(Modifier.height(14.dp))

        SectionHead("02", "Archive", "${server.backups.size} STORED")
        Spacer(Modifier.height(10.dp))

        if (server.backups.isEmpty()) {
            EmptyState(
                title = "Nothing vaulted yet",
                body = "Create a snapshot before big builds or plugin changes.",
                actionLabel = "Create snapshot",
                onAction = { Repo.createBackup(server.id) }
            )
        } else {
            server.backups.forEach { backup ->
                BackupRow(
                    backup = backup,
                    canRestore = !server.isOnline && !server.isBusy,
                    onRestore = { restoreTarget = backup },
                    onDelete = { deleteTarget = backup }
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(8.dp))
        Panel {
            SectionHead("03", "Storage")
            Spacer(Modifier.height(10.dp))
            KeyRow("World folder", Repo.formatBytes(server.worldBytes))
            KeyRow("Snapshots", Repo.formatBytes(backupBytes))
            KeyRow("Location", "App-private internal storage (removed with the app)")
            KeyRow("Restore", "Extracts over the current world folders", accent = Rust)
        }

        Spacer(Modifier.height(22.dp))
    }

    restoreTarget?.let { backup ->
        ConfirmDialog(
            title = "Restore ${backup.name}?",
            body = "The current world, nether and end folders will be replaced by this snapshot. This cannot be undone.",
            confirmLabel = "Restore",
            destructive = true,
            onDismiss = { restoreTarget = null }
        ) {
            Repo.restoreBackup(server?.id.orEmpty(), backup)
        }
    }

    deleteTarget?.let { backup ->
        ConfirmDialog(
            title = "Delete ${backup.name}?",
            body = "The archive is removed from this device. World data stays untouched.",
            confirmLabel = "Delete",
            destructive = true,
            onDismiss = { deleteTarget = null }
        ) {
            Repo.deleteBackup(server?.id.orEmpty(), backup)
        }
    }
}

@Composable
private fun BackupRow(
    backup: Backup,
    canRestore: Boolean,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .background(BasaltRaised)
            .border(1.dp, Line, RoundedCornerShape(2.dp))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Field),
                contentAlignment = Alignment.Center
            ) {
                Text("ZIP", color = Copper, fontFamily = com.cococopi.lodestone.ui.theme.JetBrainsMono, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    backup.name,
                    color = Parchment,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(2.dp))
                Mono("${formatDate(backup.createdAt)}  ·  ${Repo.formatBytes(backup.sizeBytes)}", color = Ash, size = 8.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LdButton("Restore", onRestore, enabled = canRestore)
            LdButton("Delete", onDelete, accent = Rust)
            if (!canRestore) {
                Spacer(Modifier.width(2.dp))
                Mono("STOP WORLD FIRST", color = Ash, size = 7.5.sp, modifier = Modifier.align(Alignment.CenterVertically))
            }
        }
    }
}
