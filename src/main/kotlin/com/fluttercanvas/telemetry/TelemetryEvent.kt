package com.fluttercanvas.telemetry

import java.time.Instant

data class TelemetryEvent(
    val type: String,
    val properties: Map<String, String> = emptyMap(),
    val timestamp: String = Instant.now().toString(),
)

enum class TelemetryEventType {
    PREVIEW_RENDERED,
    HOT_RELOAD,
    HOT_RESTART,
    RUNTIME_STARTED,
    RUNTIME_STOPPED,
    ERROR_OCCURRED,
    SESSION_STARTED,
    SESSION_ENDED,
    WIDGET_DISCOVERED,
    DEPENDENCY_DETECTED,
    MOCK_GENERATED,
    HARNES_GENERATED,
}
