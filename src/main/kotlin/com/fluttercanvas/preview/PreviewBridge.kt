package com.fluttercanvas.preview

import com.fluttercanvas.core.Logging
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

data class ProtocolMessage(
    val type: String,
    val requestId: String? = null,
    val widgetId: String? = null,
    val variant: VariantPayload? = null,
    val status: String? = null,
    val errorCode: String? = null,
    val message: String? = null,
    val sourceLocation: String? = null,
    val fixes: List<String>? = null,
    val matrixConfig: MatrixPayload? = null,
    val accessibilityConfig: AccessibilityPayload? = null,
    val sessionId: String? = null,
)

data class VariantPayload(
    val device: String = "pixel_8",
    val orientation: String = "portrait",
    val themeMode: String = "light",
    val locale: String = "en",
    val textScale: Double = 1.0,
    val state: String = "default",
)

data class MatrixPayload(
    val enabled: Boolean = false,
    val columns: Int = 1,
    val rows: Int = 1,
    val tiles: List<MatrixTilePayload> = emptyList(),
)

data class MatrixTilePayload(
    val device: String = "pixel_8",
    val orientation: String = "portrait",
    val themeMode: String = "light",
    val locale: String = "en",
    val textScale: Double = 1.0,
    val state: String = "default",
    val label: String = "",
)

data class AccessibilityPayload(
    val textScale: Double = 1.0,
    val highContrast: Boolean = false,
    val forceRtl: Boolean = false,
    val showTapTargets: Boolean = false,
    val showOverflow: Boolean = false,
    val showSemantics: Boolean = false,
    val colorBlindnessMode: String = "none",
    val boldText: Boolean = false,
    val reduceMotion: Boolean = false,
)

class PreviewBridge {
    private val gson: Gson = GsonBuilder().create()
    private var server: WebSocketServer? = null
    private val messageQueue: ConcurrentLinkedQueue<ProtocolMessage> = ConcurrentLinkedQueue()
    private val running = AtomicBoolean(false)

    private val responseListeners: MutableList<(ProtocolMessage) -> Unit> = mutableListOf()

    fun connect(port: Int) {
        if (running.get()) {
            Logging.info("PreviewBridge already running on port $port")
            return
        }
        Logging.info("PreviewBridge starting WebSocket server on port $port")
        server = WebSocketServer(port, this)
        server?.start()
        running.set(true)
    }

    fun connectWithPolicy(port: Int, policy: com.fluttercanvas.security.SecurityPolicy) {
        if (!policy.networkAllowed()) {
            Logging.warn("WebSocket server blocked by security policy: network access denied")
            return
        }
        connect(port)
    }

    private val sessionId: String = java.util.UUID.randomUUID().toString()

    fun getSessionId(): String = sessionId

    fun send(message: ProtocolMessage) {
        val messageWithSession = if (message.sessionId == null) {
            message.copy(sessionId = sessionId)
        } else {
            message
        }
        server?.send(gson.toJson(messageWithSession))
        Logging.debug("PreviewBridge sent: ${messageWithSession.type} (session: ${sessionId.take(8)}...)")
    }

    fun sendMatrixUpdate(config: MatrixConfig) {
        val payload = MatrixPayload(
            enabled = config.enabled,
            columns = config.tileCount.columns,
            rows = config.tileCount.rows,
            tiles = config.tiles.map { tile ->
                MatrixTilePayload(
                    device = tile.devicePreset,
                    orientation = tile.orientation,
                    themeMode = tile.themeMode,
                    locale = tile.locale,
                    textScale = tile.textScale,
                    state = tile.statePreset,
                    label = tile.label,
                )
            },
        )
        send(ProtocolMessage(type = "matrixUpdate", matrixConfig = payload))
    }

    fun sendAccessibilityUpdate(config: AccessibilityConfig) {
        val payload = AccessibilityPayload(
            textScale = config.textScale,
            highContrast = config.highContrast,
            forceRtl = config.forceRtl,
            showTapTargets = config.showTapTargets,
            showOverflow = config.showOverflow,
            showSemantics = config.showSemantics,
            colorBlindnessMode = config.colorBlindnessMode,
            boldText = config.boldText,
            reduceMotion = config.reduceMotion,
        )
        send(ProtocolMessage(type = "a11yUpdate", accessibilityConfig = payload))
    }

    fun sendSelectWidget(widgetId: String, variant: VariantPayload? = null) {
        send(ProtocolMessage(type = "selectWidget", widgetId = widgetId, variant = variant))
    }

    fun sendHotReload() {
        send(ProtocolMessage(type = "hotReload"))
    }

    fun sendHotRestart() {
        send(ProtocolMessage(type = "hotRestart"))
    }

    fun sendApplyVariant(variant: VariantPayload) {
        send(ProtocolMessage(type = "applyVariant", variant = variant))
    }

    fun sendApplyState(state: String) {
        send(ProtocolMessage(type = "applyState", status = state))
    }

    fun sendCommand(command: String, payload: ProtocolMessage? = null) {
        send(payload ?: ProtocolMessage(type = command))
    }

    fun onResponse(listener: (ProtocolMessage) -> Unit) {
        responseListeners.add(listener)
    }

    fun disconnect() {
        running.set(false)
        server?.shutdown()
        server = null
        messageQueue.clear()
        Logging.info("PreviewBridge disconnected")
    }

    fun <T> parseMessage(raw: String, clazz: Class<T>): T? {
        return try {
            gson.fromJson(raw, clazz)
        } catch (e: Exception) {
            Logging.error("Failed to parse protocol message", e)
            null
        }
    }

    internal fun handleResponse(rawJson: String) {
        try {
            val msg = gson.fromJson(rawJson, ProtocolMessage::class.java)
            if (msg != null) {
                responseListeners.forEach { it(msg) }
            }
        } catch (_: Exception) {}
    }

    companion object {
        const val DEFAULT_PORT = 8765
        const val PROTOCOL_VERSION = "1.0"
    }
}

internal class WebSocketServer(
    private val port: Int,
    private val bridge: PreviewBridge,
) : Thread("FlutterCanvas-WS") {

    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var writer: OutputStreamWriter? = null
    private var reader: BufferedReader? = null
    private val connected = AtomicBoolean(false)

    override fun run() {
        try {
            serverSocket = ServerSocket(port)
            Logging.info("WebSocket server listening on port $port")

            while (!isInterrupted) {
                try {
                    serverSocket?.soTimeout = 1000
                    val client = serverSocket?.accept() ?: continue
                    Logging.info("WebSocket client connected from ${client.inetAddress}")
                    connected.set(true)
                    clientSocket = client

                    performHandshake(client)
                    startMessageLoop(client)
                } catch (e: java.net.SocketTimeoutException) {
                    continue
                } catch (e: Exception) {
                    if (!isInterrupted) {
                        Logging.warn("WebSocket connection error: ${e.message}")
                    }
                    connected.set(false)
                }
            }
        } catch (e: Exception) {
            if (!isInterrupted) {
                Logging.error("WebSocket server error", e)
            }
        } finally {
            connected.set(false)
            cleanup()
        }
    }

    private fun performHandshake(socket: Socket) {
        val input = BufferedReader(InputStreamReader(socket.getInputStream(), "UTF-8"))
        val output = OutputStreamWriter(socket.getOutputStream(), "UTF-8")

        val headers = mutableMapOf<String, String>()
        var line = input.readLine()
        while (line != null && line.isNotEmpty()) {
            val colonIdx = line.indexOf(':')
            if (colonIdx > 0) {
                val key = line.substring(0, colonIdx).trim()
                val value = line.substring(colonIdx + 1).trim()
                headers[key] = value
            }
            line = input.readLine()
        }

        val webSocketKey = headers["Sec-WebSocket-Key"]
        if (webSocketKey != null) {
            val acceptKey = computeAcceptKey(webSocketKey)
            val response = "HTTP/1.1 101 Switching Protocols\r\n" +
                "Upgrade: websocket\r\n" +
                "Connection: Upgrade\r\n" +
                "Sec-WebSocket-Accept: $acceptKey\r\n" +
                "\r\n"
            output.write(response)
            output.flush()

            reader = input
            writer = output
            Logging.info("WebSocket handshake complete")
        } else {
            Logging.warn("Missing Sec-WebSocket-Key, closing connection")
            socket.close()
        }
    }

    private fun startMessageLoop(socket: Socket) {
        try {
            val inputStream = socket.getInputStream()
            val buffer = ByteArray(4096)

            while (connected.get() && !isInterrupted) {
                val bytesRead = inputStream.read(buffer)
                if (bytesRead <= 0) break

                val (opcode, payload) = decodeFrame(buffer, bytesRead)
                if (opcode == 0x08) {
                    Logging.info("WebSocket close frame received")
                    break
                }
                if (opcode == 0x09) {
                    sendPong()
                    continue
                }
                if (opcode == 0x01 && payload.isNotEmpty()) {
                    val message = String(payload, Charsets.UTF_8)
                    bridge.handleResponse(message)
                }
            }
        } catch (e: Exception) {
            if (connected.get()) {
                Logging.warn("WebSocket message loop error: ${e.message}")
            }
        } finally {
            connected.set(false)
            cleanup()
        }
    }

    fun send(text: String) {
        if (!connected.get()) return
        try {
            val frame = encodeTextFrame(text)
            clientSocket?.getOutputStream()?.write(frame)
            clientSocket?.getOutputStream()?.flush()
        } catch (e: Exception) {
            Logging.warn("WebSocket send error: ${e.message}")
            connected.set(false)
        }
    }

    fun shutdown() {
        interrupt()
        connected.set(false)
        cleanup()
    }

    private fun cleanup() {
        try {
            writer?.close()
        } catch (_: Exception) {}
        try {
            clientSocket?.close()
        } catch (_: Exception) {}
        try {
            serverSocket?.close()
        } catch (_: Exception) {}
    }

    private fun sendPong() {
        try {
            clientSocket?.getOutputStream()?.write(byteArrayOf(0x8A.toByte(), 0x00.toByte()))
            clientSocket?.getOutputStream()?.flush()
        } catch (_: Exception) {}
    }

    private fun encodeTextFrame(text: String): ByteArray {
        val data = text.toByteArray(Charsets.UTF_8)
        val frame = java.io.ByteArrayOutputStream()
        frame.write(0x81)

        if (data.size < 126) {
            frame.write(data.size)
        } else if (data.size < 65536) {
            frame.write(126)
            frame.write((data.size shr 8) and 0xFF)
            frame.write(data.size and 0xFF)
        } else {
            frame.write(127)
            for (i in 56 downTo 0 step 8) {
                frame.write((data.size.toLong() shr i).toInt() and 0xFF)
            }
        }
        frame.write(data)
        return frame.toByteArray()
    }

    private fun decodeFrame(buffer: ByteArray, length: Int): Pair<Int, ByteArray> {
        if (length < 2) return Pair(0x08, ByteArray(0))

        val opcode = buffer[0].toInt() and 0x0F
        val masked = (buffer[1].toInt() and 0x80) != 0
        var payloadLen = (buffer[1].toInt() and 0x7F).toLong()
        var offset = 2

        when {
            payloadLen == 126L -> {
                if (length < 4) return Pair(0x08, ByteArray(0))
                payloadLen = ((buffer[2].toInt() and 0xFF).toLong() shl 8) or (buffer[3].toInt() and 0xFF).toLong()
                offset = 4
            }
            payloadLen == 127L -> {
                if (length < 10) return Pair(0x08, ByteArray(0))
                payloadLen = 0
                for (i in 0..7) {
                    payloadLen = (payloadLen shl 8) or (buffer[2 + i].toInt() and 0xFF).toLong()
                }
                offset = 10
            }
        }

        val mask = if (masked) {
            if (length < offset + 4) return Pair(0x08, ByteArray(0))
            val maskBytes = buffer.sliceArray(offset until offset + 4)
            offset += 4
            maskBytes
        } else null

        val payloadSize = payloadLen.toInt()
        if (length < offset + payloadSize) return Pair(0x08, ByteArray(0))

        val payload = buffer.sliceArray(offset until offset + payloadSize)
        if (mask != null) {
            for (i in payload.indices) {
                payload[i] = (payload[i].toInt() xor mask[i % 4].toInt()).toByte()
            }
        }

        return Pair(opcode, payload)
    }

    private fun computeAcceptKey(key: String): String {
        val magic = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
        val sha1 = MessageDigest.getInstance("SHA-1")
        sha1.update((key + magic).toByteArray())
        return Base64.getEncoder().encodeToString(sha1.digest())
    }
}
