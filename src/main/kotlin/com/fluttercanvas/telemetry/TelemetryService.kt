package com.fluttercanvas.telemetry

import com.fluttercanvas.core.Logging
import com.fluttercanvas.security.SecurityPolicy
import com.google.gson.GsonBuilder
import java.io.File
import java.time.Instant
import java.util.concurrent.ConcurrentLinkedQueue

class TelemetryService(
    private val projectId: String = "",
    private val securityPolicy: () -> SecurityPolicy,
) {

    private val gson = GsonBuilder().create()
    private val eventQueue: ConcurrentLinkedQueue<TelemetryEvent> = ConcurrentLinkedQueue()
    private val telemetryDir: File by lazy {
        val home = System.getProperty("user.home") ?: "."
        val dir = File(home, ".intellij/flutter-canvas")
        dir.mkdirs()
        dir
    }

    fun record(type: TelemetryEventType, properties: Map<String, String> = emptyMap()) {
        if (!securityPolicy().allowTelemetry) return

        val event = TelemetryEvent(
            type = type.name,
            properties = properties + mapOf("projectId" to projectId),
        )
        eventQueue.add(event)
        flushIfNeeded()
    }

    fun recordPreview(widgetName: String, widgetKind: String, dependencyCount: Int) {
        record(TelemetryEventType.PREVIEW_RENDERED, mapOf(
            "widgetName" to widgetName,
            "widgetKind" to widgetKind,
            "dependencyCount" to dependencyCount.toString(),
        ))
    }

    fun recordHotReload(success: Boolean, durationMs: Long) {
        record(TelemetryEventType.HOT_RELOAD, mapOf(
            "success" to success.toString(),
            "durationMs" to durationMs.toString(),
        ))
    }

    fun recordError(code: String, message: String) {
        record(TelemetryEventType.ERROR_OCCURRED, mapOf(
            "errorCode" to code,
            "errorMessage" to message,
        ))
    }

    fun recordSessionStarted(widgetName: String) {
        record(TelemetryEventType.SESSION_STARTED, mapOf("widgetName" to widgetName))
    }

    fun recordSessionEnded(durationMs: Long) {
        record(TelemetryEventType.SESSION_ENDED, mapOf("durationMs" to durationMs.toString()))
    }

    fun flush() {
        if (!securityPolicy().allowTelemetry) {
            eventQueue.clear()
            return
        }

        val events = mutableListOf<TelemetryEvent>()
        while (eventQueue.isNotEmpty()) {
            eventQueue.poll()?.let { events.add(it) }
        }

        if (events.isEmpty()) return

        try {
            val jsonLines = events.joinToString("\n") { gson.toJson(it) }
            val file = File(telemetryDir, "telemetry.jsonl")
            file.appendText(jsonLines + "\n")
            Logging.debug("Telemetry: flushed ${events.size} events")
        } catch (e: Exception) {
            Logging.warn("Failed to flush telemetry: ${e.message}")
        }
    }

    private fun flushIfNeeded() {
        if (eventQueue.size >= 10) {
            flush()
        }
    }

    fun getEventCount(): Int = eventQueue.size

    fun getLogFilePath(): String = File(telemetryDir, "telemetry.jsonl").absolutePath

    fun clear() {
        eventQueue.clear()
        val file = File(telemetryDir, "telemetry.jsonl")
        if (file.exists()) file.delete()
    }
}
