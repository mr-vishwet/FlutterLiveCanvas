package com.fluttercanvas.security

data class SecurityPolicy(
    val allowNetwork: Boolean = false,
    val allowTelemetry: Boolean = false,
    val allowExternalBrowser: Boolean = true,
    val allowEnvironmentPassthrough: Boolean = false,
    val allowAiAssistance: Boolean = false,
    val allowGeneratedCodePromotion: Boolean = false,
    val allowedEnvVars: List<String> = emptyList(),
    val previewSandboxEnabled: Boolean = true,
    val auditLogEnabled: Boolean = true,
) {
    fun networkAllowed(): Boolean {
        if (!previewSandboxEnabled) return true
        return allowNetwork
    }

    fun envVarAllowed(name: String): Boolean {
        if (!previewSandboxEnabled) return true
        if (!allowEnvironmentPassthrough) return false
        return allowedEnvVars.isEmpty() || name in allowedEnvVars
    }

    fun toDiagnosticSummary(): String {
        val restrictions = mutableListOf<String>()
        if (!allowNetwork) restrictions.add("Network: denied")
        if (!allowExternalBrowser) restrictions.add("Browser fallback: denied")
        if (!allowEnvironmentPassthrough) restrictions.add("Env passthrough: denied")
        return if (restrictions.isEmpty()) "No restrictions" else restrictions.joinToString("; ")
    }
}
