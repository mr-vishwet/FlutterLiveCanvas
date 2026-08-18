package com.fluttercanvas.security

import com.fluttercanvas.core.Logging
import com.fluttercanvas.diagnostics.DiagnosticCode
import com.fluttercanvas.diagnostics.DiagnosticsEngine

enum class SecurityAction(val displayName: String) {
    PREVIEW_RENDER("Preview Widget"),
    NETWORK_ACCESS("Network Access"),
    AI_ASSISTANCE("AI Assistance"),
    EXTERNAL_BROWSER("External Browser"),
    ENVIRONMENT_PASSTHROUGH("Environment Variable Passthrough"),
    CODE_PROMOTION("Generated Code Promotion"),
    AUDIT_LOGGING("Audit Logging"),
    TELEMETRY("Telemetry"),
}

sealed class PolicyViolation(val action: SecurityAction, val message: String) {
    class Denied(action: SecurityAction) : PolicyViolation(action, "${action.displayName} is disabled by security policy")
    class SandboxBlocked(action: SecurityAction) : PolicyViolation(action, "${action.displayName} blocked by sandbox")
}

class SecurityEnforcer(
    private var policy: SecurityPolicy = SecurityPolicy(),
    private val diagnosticsEngine: DiagnosticsEngine? = null,
) {

    fun updatePolicy(newPolicy: SecurityPolicy) {
        policy = newPolicy
        Logging.info("Security policy updated: ${policy.toDiagnosticSummary()}")
    }

    fun getPolicy(): SecurityPolicy = policy

    fun isActionAllowed(action: SecurityAction): Boolean {
        return when (action) {
            SecurityAction.PREVIEW_RENDER -> true
            SecurityAction.NETWORK_ACCESS -> policy.networkAllowed()
            SecurityAction.AI_ASSISTANCE -> policy.allowAiAssistance
            SecurityAction.EXTERNAL_BROWSER -> policy.allowExternalBrowser
            SecurityAction.ENVIRONMENT_PASSTHROUGH -> policy.envVarAllowed("*")
            SecurityAction.CODE_PROMOTION -> policy.allowGeneratedCodePromotion
            SecurityAction.AUDIT_LOGGING -> policy.auditLogEnabled
            SecurityAction.TELEMETRY -> policy.allowTelemetry
        }
    }

    fun check(action: SecurityAction): PolicyViolation? {
        return if (isActionAllowed(action)) null else PolicyViolation.Denied(action)
    }

    fun require(action: SecurityAction) {
        val violation = check(action)
        if (violation != null) {
            diagnosticsEngine?.report(
                code = DiagnosticCode.NetworkBlocked,
                message = violation.message,
            )
            throw SecurityException(violation.message)
        }
    }

    fun <T> requireAllowed(action: SecurityAction, block: () -> T): T {
        require(action)
        return block()
    }

    fun requireEnvVar(name: String): Boolean {
        if (!policy.previewSandboxEnabled) return true
        if (!policy.allowEnvironmentPassthrough) {
            Logging.warn("Environment variable '$name' blocked by sandbox policy")
            return false
        }
        if (policy.allowedEnvVars.isNotEmpty() && name !in policy.allowedEnvVars) {
            Logging.warn("Environment variable '$name' not in allowed list")
            return false
        }
        return true
    }

    fun getRestrictionsSummary(): String {
        val restrictions = mutableListOf<String>()
        if (!policy.allowNetwork) restrictions.add("Network: DENIED")
        if (!policy.allowTelemetry) restrictions.add("Telemetry: DENIED")
        if (!policy.allowAiAssistance) restrictions.add("AI: DENIED")
        if (!policy.allowExternalBrowser) restrictions.add("External browser: DENIED")
        if (!policy.allowEnvironmentPassthrough) restrictions.add("Env passthrough: DENIED")
        if (!policy.allowGeneratedCodePromotion) restrictions.add("Code promotion: DENIED")
        if (policy.previewSandboxEnabled) restrictions.add("Sandbox: ENABLED")
        return if (restrictions.isEmpty()) "No restrictions" else restrictions.joinToString(" | ")
    }
}
