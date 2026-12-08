package com.cococopi.lodestone.model

import java.util.UUID

enum class ServerStatus { STOPPED, PREPARING, ONLINE, STOPPING, CRASHED }

data class Player(val name: String, val joinedAt: Long = System.currentTimeMillis())

data class Addon(
    val folder: String,
    val name: String,
    val blurb: String,
    val enabled: Boolean
)

data class Backup(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val sizeBytes: Long = 0L,
    val file: String = ""
)

data class Server(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val worldName: String,
    val motd: String = "A world hosted from a phone",
    val port: Int = 25565,
    val maxPlayers: Int = 10,
    val viewDistance: Int = 8,
    val onlineMode: Boolean = true,
    val whitelistEnabled: Boolean = false,
    val whitelist: List<String> = emptyList(),
    val stopWhenEmpty: Boolean = true,
    val seed: Long = 0L,
    val status: ServerStatus = ServerStatus.STOPPED,
    val stopReason: String? = null,
    val startedAt: Long? = null,
    val uptimeMs: Long = 0L,
    val pingMs: Int = 0,
    val players: List<Player> = emptyList(),
    val addons: List<Addon> = emptyList(),
    val backups: List<Backup> = emptyList(),
    val installed: Boolean = false,
    val worldBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isOnline: Boolean get() = status == ServerStatus.ONLINE
    val isBusy: Boolean get() = status == ServerStatus.PREPARING || status == ServerStatus.STOPPING
}

data class LogLine(val time: String, val text: String, val kind: Int = 0)

data class AppState(
    val servers: List<Server> = emptyList(),
    val selectedId: String? = null,
    val logs: Map<String, List<LogLine>> = emptyMap(),
    val lanIp: String = "0.0.0.0",
    val totalPlayMs: Long = 0L
) {
    val selected: Server? get() = servers.firstOrNull { it.id == selectedId }
}
