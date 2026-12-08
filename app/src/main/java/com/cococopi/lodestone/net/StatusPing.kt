package com.cococopi.lodestone.net

import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import org.json.JSONObject

data class ServerStatusInfo(
    val version: String,
    val online: Int,
    val max: Int,
    val sample: List<String>,
    val motd: String,
    val latencyMs: Int
)

/**
 * Real Minecraft Server List Ping client. Cuberite answers this itself, so every
 * number shown on the dashboard comes from the running server.
 */
object StatusPing {

    fun query(host: String, port: Int, timeoutMs: Int = 1500): ServerStatusInfo? {
        val started = System.currentTimeMillis()
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                socket.soTimeout = timeoutMs
                val out = DataOutputStream(socket.getOutputStream())
                val input = DataInputStream(socket.getInputStream())

                val handshake = Packet()
                handshake.varInt(0)
                handshake.varInt(340) // 1.12.2, understood by Cuberite
                handshake.string(host)
                handshake.unsignedShort(port)
                handshake.varInt(1)
                handshake.frame(out)

                val request = Packet()
                request.varInt(0)
                request.frame(out)
                out.flush()

                val length = readVarInt(input)
                if (length <= 0 || length > 4 * 1024 * 1024) return null
                val packetId = readVarInt(input)
                if (packetId != 0) return null
                val jsonLength = readVarInt(input)
                if (jsonLength <= 0 || jsonLength > 4 * 1024 * 1024) return null
                val bytes = ByteArray(jsonLength)
                input.readFully(bytes)
                val json = JSONObject(String(bytes, Charsets.UTF_8))
                val players = json.optJSONObject("players")
                val sample = mutableListOf<String>()
                players?.optJSONArray("sample")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let(sample::add)
                    }
                }
                val description = json.opt("description")
                val motd = when (description) {
                    is String -> description
                    is JSONObject -> description.optString("text")
                    else -> ""
                }
                ServerStatusInfo(
                    version = json.optJSONObject("version")?.optString("name").orEmpty(),
                    online = players?.optInt("online") ?: 0,
                    max = players?.optInt("max") ?: 0,
                    sample = sample,
                    motd = motd,
                    latencyMs = (System.currentTimeMillis() - started).toInt().coerceAtLeast(1)
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private class Packet {
        private val buffer = java.io.ByteArrayOutputStream()
        private val out = DataOutputStream(buffer)

        fun varInt(value: Int) {
            var v = value
            while (true) {
                if (v and 0x7F.inv() == 0) {
                    out.writeByte(v)
                    break
                }
                out.writeByte((v and 0x7F) or 0x80)
                v = v ushr 7
            }
        }

        fun string(value: String) {
            val bytes = value.toByteArray(Charsets.UTF_8)
            varInt(bytes.size)
            out.write(bytes)
        }

        fun unsignedShort(value: Int) {
            out.writeShort(value)
        }

        fun frame(target: DataOutputStream) {
            val body = buffer.toByteArray()
            var v = body.size
            while (true) {
                if (v and 0x7F.inv() == 0) {
                    target.writeByte(v)
                    break
                }
                target.writeByte((v and 0x7F) or 0x80)
                v = v ushr 7
            }
            target.write(body)
        }
    }

    private fun readVarInt(input: DataInputStream): Int {
        var value = 0
        var position = 0
        while (true) {
            val b = input.readUnsignedByte()
            value = value or ((b and 0x7F) shl position)
            if (b and 0x80 == 0) break
            position += 7
            if (position >= 32) return -1
        }
        return value
    }
}
