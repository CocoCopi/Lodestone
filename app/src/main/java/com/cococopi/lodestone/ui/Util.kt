package com.cococopi.lodestone.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import com.cococopi.lodestone.model.Server
import com.cococopi.lodestone.model.ServerStatus
import com.cococopi.lodestone.ui.theme.Ash
import com.cococopi.lodestone.ui.theme.Copper
import com.cococopi.lodestone.ui.theme.Ember
import com.cococopi.lodestone.ui.theme.Rust
import com.cococopi.lodestone.ui.theme.Sage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun statusWord(server: Server): String = when (server.status) {
    ServerStatus.STOPPED -> "OFFLINE"
    ServerStatus.PREPARING -> "BOOTING"
    ServerStatus.ONLINE -> "LIVE"
    ServerStatus.STOPPING -> "STOPPING"
    ServerStatus.CRASHED -> "FAULT"
}

fun statusColor(server: Server) = when (server.status) {
    ServerStatus.ONLINE -> Sage
    ServerStatus.PREPARING, ServerStatus.STOPPING -> Ember
    ServerStatus.CRASHED -> Rust
    ServerStatus.STOPPED -> Ash
}

fun formatDuration(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    val hours = total / 3600L
    val minutes = (total % 3600L) / 60L
    val seconds = total % 60L
    return when {
        hours > 0L -> String.format(Locale.US, "%dh %02dm", hours, minutes)
        minutes > 0L -> String.format(Locale.US, "%dm %02ds", minutes, seconds)
        else -> "${seconds}s"
    }
}

fun formatDate(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.US).format(Date(timestamp))

fun initials(name: String): String {
    val clean = name.trim()
    if (clean.isEmpty()) return "??"
    return if (clean.length == 1) clean.uppercase()
    else clean.take(2).uppercase()
}

fun copyText(context: Context, label: String, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun ordinal(index: Int): String = String.format(Locale.US, "%02d", index + 1)

fun serverAddress(lanIp: String, server: Server): String = "$lanIp:${server.port}"

val reservedAddonNames = setOf(
    "Core", "ChatLog", "Debuggers", "DumpInfo", "NetworkTest",
    "HookNotify", "ProtectionAreas", "APIDump", "TestLuaRocks"
)

fun addonTitle(folder: String): String = when (folder) {
    "APIDump" -> "API Dump"
    "ChatLog" -> "Chat Log"
    "DumpInfo" -> "Dump Info"
    "HookNotify" -> "Hook Notify"
    "NetworkTest" -> "Network Test"
    "ProtectionAreas" -> "Protection Areas"
    "TestLuaRocks" -> "LuaRocks Test"
    else -> folder
}

fun engineTint(online: Boolean) = if (online) Sage else Copper

val copperTint = Copper
