package com.example.net

import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** Человек, подключившийся к комнате по ссылке. */
class Human(
    val id: String,
    var name: String,
    var roleId: String = "",
    var seat: Int = -1
)

/**
 * Встроенный локальный сервер: отдаёт страницу входа, держит WebSocket-комнату,
 * лобби-чат, голосовую трансляцию и состояние партии.
 *
 * Чистый Kotlin (только java.net / java.io), чтобы файл компилировался отдельно
 * от Android. Android-слой передаёт сюда html страницы и колбэки.
 */
class LanServer(
    private val htmlProvider: () -> String,
    val roomCode: String
) {
    /** id → человек */
    val humans: MutableMap<String, Human> = linkedMapOf()

    var onChat: ((Human, String) -> Unit)? = null
    var onVote: ((Human, String) -> Unit)? = null
    var onSpeech: ((Human, String) -> Unit)? = null
    var onJoin: ((Human) -> Unit)? = null
    var onLeave: ((Human) -> Unit)? = null
    /** Состояние партии в JSON, отдаётся и по /state, и в сокет. */
    var onState: (() -> String)? = null

    @Volatile
    private var running = false
    private var serverSocket: ServerSocket? = null
    private val clients = CopyOnWriteArrayList<Client>()

    private class Client(
        val socket: Socket,
        val out: OutputStream,
        var human: Human?
    )

    // ---------------------------------------------------------------- старт/стоп

    /** Поднимает сервер на порту, возвращает фактический порт. */
    fun start(port: Int): Int {
        val ss = ServerSocket(port)
        serverSocket = ss
        running = true
        thread(isDaemon = true, name = "lan-accept") {
            while (running) {
                try {
                    val s = ss.accept()
                    thread(isDaemon = true, name = "lan-client") { handle(s) }
                } catch (e: Exception) {
                    if (running) { /* сокет закрыт — выходим молча */ }
                    return@thread
                }
            }
        }
        return ss.localPort
    }

    fun stop() {
        running = false
        try { serverSocket?.close() } catch (e: Exception) { }
        serverSocket = null
        for (c in clients) {
            try { c.socket.close() } catch (e: Exception) { }
        }
        clients.clear()
        synchronized(humans) {
            humans.keys.toList().forEach { id ->
                val h = humans[id]
                if (h != null) { onLeave?.invoke(h) }
            }
            humans.clear()
        }
    }

    val isRunning: Boolean get() = running

    fun humanList(): List<Human> = synchronized(humans) { humans.values.toList() }

    // ---------------------------------------------------------------- рассылки

    fun publish(stateJson: String) {
        val msg = "{\"t\":\"state\",\"state\":$stateJson}"
        for (c in clients) {
            try { sendText(c.out, msg) } catch (e: Exception) { drop(c) }
        }
    }

    fun broadcastChat(name: String, text: String) {
        val msg = "{\"t\":\"chat\",\"from\":\"host\",\"name\":${esc(name)},\"text\":${esc(text)}}"
        for (c in clients) {
            try { sendText(c.out, msg) } catch (e: Exception) { drop(c) }
        }
    }

    fun notify(humanId: String, text: String) {
        val msg = "{\"t\":\"sys\",\"text\":${esc(text)}}"
        for (c in clients) {
            if (c.human?.id == humanId) {
                try { sendText(c.out, msg) } catch (e: Exception) { drop(c) }
            }
        }
    }

    /** Просим игрока-человека сказать речь или проголосовать. */
    fun ask(humanId: String, kind: String, prompt: String, options: List<String>, sec: Int) {
        val opts = options.joinToString(",") { esc(it) }
        val msg = "{\"t\":\"ask\",\"kind\":${esc(kind)},\"prompt\":${esc(prompt)},\"options\":[$opts],\"sec\":$sec}"
        for (c in clients) {
            if (c.human?.id == humanId) {
                try { sendText(c.out, msg) } catch (e: Exception) { drop(c) }
            }
        }
    }

    fun sendRole(humanId: String, roleId: String, roleName: String, seat: Int) {
        val msg = "{\"t\":\"role\",\"role\":${esc(roleId)},\"name\":${esc(roleName)},\"seat\":$seat}"
        for (c in clients) {
            if (c.human?.id == humanId) {
                try { sendText(c.out, msg) } catch (e: Exception) { drop(c) }
            }
        }
    }

    // ---------------------------------------------------------------- HTTP

    private fun handle(socket: Socket) {
        var client: Client? = null
        try {
            socket.tcpNoDelay = true
            val input = socket.getInputStream()
            val out = socket.getOutputStream()
            val head = readHead(input) ?: return
            val firstLine = head.lineSequence().firstOrNull() ?: return
            val parts = firstLine.split(" ")
            val path = if (parts.size > 1) parts[1] else "/"
            val headers = parseHeaders(head)

            val upgrade = headers["upgrade"]?.lowercase()
            if (upgrade != null && upgrade.contains("websocket")) {
                if (!handshake(input, out, headers)) return
                val c = Client(socket, out, null)
                client = c
                clients.add(c)
                wsLoop(c, input)
            } else {
                val body = when {
                    path.startsWith("/state") -> onState?.invoke() ?: "{}"
                    path.startsWith("/health") -> "{\"ok\":true,\"room\":${esc(roomCode)}}"
                    path.startsWith("/voice") -> "{\"ok\":true}"
                    else -> htmlProvider()
                }
                val isJson = path.startsWith("/state") || path.startsWith("/health")
                val bytes = body.toByteArray(Charsets.UTF_8)
                val header = "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: " + (if (isJson) "application/json; charset=utf-8" else "text/html; charset=utf-8") + "\r\n" +
                        "Cache-Control: no-store\r\n" +
                        "Access-Control-Allow-Origin: *\r\n" +
                        "Content-Length: " + bytes.size + "\r\n" +
                        "Connection: close\r\n\r\n"
                out.write(header.toByteArray(Charsets.UTF_8))
                out.write(bytes)
                out.flush()
            }
        } catch (e: Exception) {
            // обрыв соединения — не считаем ошибкой
        } finally {
            if (client == null) { try { socket.close() } catch (e: Exception) { } }
        }
    }

    private fun readHead(input: InputStream): String? {
        val buf = StringBuilder()
        var last4 = 0
        while (true) {
            val b = input.read()
            if (b < 0) return if (buf.isEmpty()) null else buf.toString()
            buf.append(b.toChar())
            last4 = (last4 shl 8) or b
            if (last4 == 0x0D0A0D0A) return buf.toString()
            if (buf.length > 16384) return buf.toString()
        }
    }

    private fun parseHeaders(head: String): MutableMap<String, String> {
        val map = mutableMapOf<String, String>()
        head.lineSequence().drop(1).forEach { line ->
            val i = line.indexOf(':')
            if (i > 0) map[line.substring(0, i).trim().lowercase()] = line.substring(i + 1).trim()
        }
        return map
    }

    private fun handshake(input: InputStream, out: OutputStream, headers: Map<String, String>): Boolean {
        val key = headers["sec-websocket-key"] ?: return false
        val magic = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
        val sha = MessageDigest.getInstance("SHA-1").digest((key + magic).toByteArray(Charsets.UTF_8))
        val accept = b64enc(sha)
        val resp = "HTTP/1.1 101 Switching Protocols\r\n" +
                "Upgrade: websocket\r\n" +
                "Connection: Upgrade\r\n" +
                "Sec-WebSocket-Accept: $accept\r\n\r\n"
        out.write(resp.toByteArray(Charsets.UTF_8))
        out.flush()
        return true
    }

    // ---------------------------------------------------------------- WebSocket

    private class Frame(val opcode: Int, val payload: ByteArray, val fin: Boolean)

    private fun readFully(input: InputStream, arr: ByteArray): Boolean {
        var off = 0
        while (off < arr.size) {
            val n = input.read(arr, off, arr.size - off)
            if (n < 0) return false
            off += n
        }
        return true
    }

    private fun readFrame(input: InputStream): Frame? {
        val b0 = input.read()
        if (b0 < 0) return null
        val b1 = input.read()
        if (b1 < 0) return null
        val fin = (b0 and 0x80) != 0
        val opcode = b0 and 0x0F
        val masked = (b1 and 0x80) != 0
        var len = (b1 and 0x7F).toLong()
        if (len == 126L) {
            val h = input.read(); val l = input.read()
            if (h < 0 || l < 0) return null
            len = (((h shl 8) or l) and 0xFFFF).toLong()
        } else if (len == 127L) {
            var v = 0L
            for (i in 0 until 8) {
                val b = input.read(); if (b < 0) return null
                v = (v shl 8) or b.toLong()
            }
            len = v
        }
        val mask = if (masked) ByteArray(4) else null
        if (mask != null && !readFully(input, mask)) return null
        if (len < 0 || len > 8_000_000L) return null
        val payload = ByteArray(len.toInt())
        if (payload.isNotEmpty() && !readFully(input, payload)) return null
        if (mask != null) {
            for (i in payload.indices) payload[i] = (payload[i].toInt() xor mask[i % 4].toInt()).toByte()
        }
        return Frame(opcode, payload, fin)
    }

    private fun sendText(out: OutputStream, text: String) {
        val payload = text.toByteArray(Charsets.UTF_8)
        val header = ByteArray(10)
        var n = 0
        header[n++] = 0x81.toByte()
        if (payload.size < 126) {
            header[n++] = payload.size.toByte()
        } else if (payload.size < 65536) {
            header[n++] = 126
            header[n++] = ((payload.size shr 8) and 0xFF).toByte()
            header[n++] = (payload.size and 0xFF).toByte()
        } else {
            header[n++] = 127
            val size = payload.size.toLong()
            for (i in 7 downTo 0) header[n++] = ((size shr (8 * i)) and 0xFF).toByte()
        }
        synchronized(out) {
            out.write(header, 0, n)
            out.write(payload)
            out.flush()
        }
    }

    private fun sendPong(out: OutputStream, payload: ByteArray) {
        val header = ByteArray(2)
        header[0] = 0x8A.toByte()
        header[1] = payload.size.toByte()
        try {
            synchronized(out) {
                out.write(header)
                out.write(payload)
                out.flush()
            }
        } catch (e: Exception) { }
    }

    private fun wsLoop(client: Client, input: InputStream) {
        val acc = StringBuilder()
        while (running) {
            val f = readFrame(input) ?: break
            when (f.opcode) {
                0x8 -> break                       // close
                0x9 -> sendPong(client.out, f.payload) // ping
                0xA -> { }                          // pong
                0x1, 0x2, 0x0 -> {
                    acc.append(String(f.payload, Charsets.UTF_8))
                    if (f.fin) {
                        val msg = acc.toString()
                        acc.setLength(0)
                        try { onWsMessage(client, msg) } catch (e: Exception) { }
                    }
                }
            }
        }
        drop(client)
    }

    private fun drop(client: Client) {
        clients.remove(client)
        val h = client.human
        synchronized(humans) {
            if (h != null && humans.containsKey(h.id)) {
                val others = clients.any { it.human?.id == h.id }
                if (!others) {
                    humans.remove(h.id)
                    onLeave?.invoke(h)
                }
            }
        }
        try { client.socket.close() } catch (e: Exception) { }
        sendPresence()
    }

    private fun sendPresence() {
        val list = humanList().joinToString(",") { "{\"id\":${esc(it.id)},\"name\":${esc(it.name)}}" }
        val msg = "{\"t\":\"presence\",\"humans\":[$list]}"
        for (c in clients) {
            try { sendText(c.out, msg) } catch (e: Exception) { drop(c) }
        }
    }

    private fun onWsMessage(client: Client, raw: String) {
        val t = jsonStr(raw, "t") ?: return
        when (t) {
            "join" -> {
                val name = (jsonStr(raw, "name") ?: "").trim().ifBlank { "Гость" }.take(24)
                val existing = client.human
                val human = if (existing != null) {
                    existing.name = name
                    existing
                } else {
                    val h = Human(id = newId(), name = name)
                    synchronized(humans) { humans[h.id] = h }
                    onJoin?.invoke(h)
                    h
                }
                client.human = human
                sendText(client.out, "{\"t\":\"hello\",\"id\":${esc(human.id)},\"room\":${esc(roomCode)},\"name\":${esc(human.name)}}")
                sendPresence()
                val st = onState?.invoke()
                if (st != null) sendText(client.out, "{\"t\":\"state\",\"state\":$st}")
            }

            "chat" -> {
                val h = client.human ?: return
                val text = (jsonStr(raw, "text") ?: "").take(500)
                if (text.isBlank()) return
                val msg = "{\"t\":\"chat\",\"from\":${esc(h.id)},\"name\":${esc(h.name)},\"text\":${esc(text)}}"
                for (c in clients) {
                    try { sendText(c.out, msg) } catch (e: Exception) { drop(c) }
                }
                onChat?.invoke(h, text)
            }

            "voice" -> {
                val h = client.human ?: return
                val data = jsonStr(raw, "d") ?: return
                if (data.length > 400_000) return
                val msg = "{\"t\":\"voice\",\"from\":${esc(h.id)},\"name\":${esc(h.name)},\"d\":${esc(data)}}"
                for (c in clients) {
                    if (c.human?.id != h.id) {
                        try { sendText(c.out, msg) } catch (e: Exception) { drop(c) }
                    }
                }
            }

            "vote" -> {
                val h = client.human ?: return
                val target = jsonStr(raw, "target") ?: return
                onVote?.invoke(h, target)
            }

            "speech" -> {
                val h = client.human ?: return
                val text = (jsonStr(raw, "text") ?: "").take(600)
                onSpeech?.invoke(h, text)
            }
        }
    }

    // ---------------------------------------------------------------- утилиты

    private fun newId(): String {
        val chars = "abcdefghijkmnpqrstuvwxyz23456789"
        val rnd = java.util.Random()
        val sb = StringBuilder()
        repeat(6) { sb.append(chars[rnd.nextInt(chars.length)]) }
        return sb.toString()
    }

    companion object {
        /** Экранирование строки в JSON. */
        fun esc(s: String): String {
            val sb = StringBuilder("\"")
            for (ch in s) {
                when (ch) {
                    '"' -> sb.append("\\\"")
                    '\\' -> sb.append("\\\\")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    else -> if (ch.code < 0x20) sb.append(" ") else sb.append(ch)
                }
            }
            return sb.append("\"").toString()
        }

        /** Простое доставание строкового поля из JSON (хватает для нашего протокола). */
        fun jsonStr(json: String, key: String): String? {
            val k = "\"" + key + "\""
            val i = json.indexOf(k)
            if (i < 0) return null
            var j = json.indexOf(':', i + k.length)
            if (j < 0) return null
            j++
            while (j < json.length && json[j] == ' ') j++
            if (j >= json.length || json[j] != '"') return null
            j++
            val sb = StringBuilder()
            while (j < json.length) {
                val c = json[j]
                if (c == '\\' && j + 1 < json.length) {
                    val n = json[j + 1]
                    sb.append(
                        when (n) {
                            'n' -> '\n'; 'r' -> '\r'; 't' -> '\t'; '"' -> '"'; '\\' -> '\\'; '/' -> '/'
                            else -> n
                        }
                    )
                    j += 2
                    continue
                }
                if (c == '"') break
                sb.append(c)
                j++
            }
            return sb.toString()
        }

        /** Код комнаты из 4 символов. */
        fun makeRoomCode(): String {
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val rnd = java.util.Random()
            val sb = StringBuilder()
            repeat(4) { sb.append(chars[rnd.nextInt(chars.length)]) }
            return sb.toString()
        }
    }
}

/** Сетевые адреса устройства. */
object NetUtil {

    /** IPv4-адрес в локальной сети (Wi-Fi), либо null. */
    fun lanIp(): String? {
        try {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (iface in java.util.Collections.list(ifaces)) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in java.util.Collections.list(iface.inetAddresses)) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return addr.hostAddress
                    }
                }
            }
        } catch (e: Exception) { }
        return null
    }
}

// --- Base64 своими руками: java.util.Base64 требует Android 8+, а minSdk = 24 ---

private const val B64_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

/** Кодирует байты в Base64 (стандартный алфавит, с '=' на хвосте). */
private fun b64enc(data: ByteArray): String {
    val out = StringBuilder((data.size + 2) / 3 * 4)
    var i = 0
    while (i < data.size) {
        val b0 = data[i].toInt() and 0xFF
        val b1 = if (i + 1 < data.size) data[i + 1].toInt() and 0xFF else -1
        val b2 = if (i + 2 < data.size) data[i + 2].toInt() and 0xFF else -1
        out.append(B64_CHARS[b0 shr 2])
        out.append(B64_CHARS[((b0 and 0x03) shl 4) or (if (b1 >= 0) b1 shr 4 else 0)])
        if (b1 >= 0) {
            out.append(B64_CHARS[((b1 and 0x0F) shl 2) or (if (b2 >= 0) b2 shr 6 else 0)])
        } else {
            out.append('=')
        }
        if (b2 >= 0) out.append(B64_CHARS[b2 and 0x3F]) else out.append('=')
        i += 3
    }
    return out.toString()
}