package com.fluttercanvas.security

import com.fluttercanvas.core.Logging
import com.google.gson.GsonBuilder
import java.io.File
import java.time.Instant

data class AuditEvent(
    val timestamp: String = Instant.now().toString(),
    val projectId: String = "",
    val eventType: AuditEventType,
    val detail: String = "",
    val severity: String = "INFO",
    val source: String = "FlutterCanvas",
)

enum class AuditEventType {
    PREVIEW_STARTED,
    PREVIEW_STOPPED,
    WIDGET_DISCOVERED,
    HARNESS_GENERATED,
    RUNTIME_STARTED,
    RUNTIME_STOPPED,
    HOT_RELOAD,
    HOT_RESTART,
    POLICY_CHANGED,
    SECRET_REDACTED,
    AI_REQUEST,
    ERROR_OCCURRED,
    SESSION_STARTED,
    SESSION_ENDED,
    SETTINGS_CHANGED,
}

class AuditLogger(
    private val enabled: Boolean = true,
    private val projectId: String = "",
) {

    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val auditDir: File by lazy {
        val home = System.getProperty("user.home") ?: "."
        val dir = File(home, ".intellij/flutter-canvas")
        dir.mkdirs()
        dir
    }

    fun log(eventType: AuditEventType, detail: String = "", severity: String = "INFO") {
        if (!enabled) return

        val event = AuditEvent(
            projectId = projectId,
            eventType = eventType,
            detail = detail,
            severity = severity,
        )

        try {
            val jsonLine = gson.toJson(event) + "\n"
            val file = File(auditDir, "audit.jsonl")
            file.appendText(jsonLine)
            Logging.debug("Audit: ${eventType.name} — $detail")
        } catch (e: Exception) {
            Logging.warn("Failed to write audit event: ${e.message}")
        }
    }

    fun logPolicyChange(oldPolicy: SecurityPolicy, newPolicy: SecurityPolicy) {
        val changes = mutableListOf<String>()
        if (oldPolicy.allowNetwork != newPolicy.allowNetwork) {
            changes.add("network: ${oldPolicy.allowNetwork} → ${newPolicy.allowNetwork}")
        }
        if (oldPolicy.allowTelemetry != newPolicy.allowTelemetry) {
            changes.add("telemetry: ${oldPolicy.allowTelemetry} → ${newPolicy.allowTelemetry}")
        }
        if (oldPolicy.allowAiAssistance != newPolicy.allowAiAssistance) {
            changes.add("ai: ${oldPolicy.allowAiAssistance} → ${newPolicy.allowAiAssistance}")
        }
        if (oldPolicy.previewSandboxEnabled != newPolicy.previewSandboxEnabled) {
            changes.add("sandbox: ${oldPolicy.previewSandboxEnabled} → ${newPolicy.previewSandboxEnabled}")
        }
        if (oldPolicy.auditLogEnabled != newPolicy.auditLogEnabled) {
            changes.add("audit: ${oldPolicy.auditLogEnabled} → ${newPolicy.auditLogEnabled}")
        }

        if (changes.isNotEmpty()) {
            log(AuditEventType.POLICY_CHANGED, changes.joinToString("; "))
        }
    }

    fun export(): List<AuditEvent> {
        val file = File(auditDir, "audit.jsonl")
        if (!file.exists()) return emptyList()
        return try {
            file.readLines().mapNotNull { line ->
                try {
                    gson.fromJson(line, AuditEvent::class.java)
                } catch (_: Exception) {
                    null
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clear() {
        val file = File(auditDir, "audit.jsonl")
        if (file.exists()) {
            file.delete()
            Logging.info("Audit log cleared")
        }
    }

    fun getLogFilePath(): String {
        return File(auditDir, "audit.jsonl").absolutePath
    }
}
