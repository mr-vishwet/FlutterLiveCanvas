package com.fluttercanvas.plugin

import com.intellij.openapi.components.*
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.util.xmlb.XmlSerializerUtil
import com.intellij.util.xmlb.annotations.OptionTag
import com.fluttercanvas.core.Logging
import com.fluttercanvas.diagnostics.DiagnosticsEngine
import com.fluttercanvas.discovery.WidgetDiscoveryService
import com.fluttercanvas.preview.*
import com.fluttercanvas.security.SecurityEnforcer
import com.fluttercanvas.security.SecurityPolicy
import com.fluttercanvas.ui.PreviewHistoryManager

@Service(Service.Level.PROJECT)
@State(name = "FlutterCanvasSettings", storages = [Storage("fluttercanvas.xml")])
class FlutterCanvasProjectService(val project: Project) : PersistentStateComponent<FlutterCanvasSettings> {

    val discoveryService: WidgetDiscoveryService = WidgetDiscoveryService()
    val diagnosticsEngine: DiagnosticsEngine = DiagnosticsEngine()
    val runtimeManager: PreviewRuntimeManager = PreviewRuntimeManager(project)
    val previewBridge: PreviewBridge = PreviewBridge()
    val sessionManager: PreviewSessionManager = PreviewSessionManager(project)
    val historyManager: PreviewHistoryManager = PreviewHistoryManager(project.name)
    val changeClassifier: ChangeClassifier = ChangeClassifier()
    val securityEnforcer: SecurityEnforcer = SecurityEnforcer(diagnosticsEngine = diagnosticsEngine)

    var currentPreviewPlan: PreviewPlan? = null
        private set

    var currentMetadata: WidgetMetadata? = null
        private set

    @Volatile
    var settings: FlutterCanvasSettings = FlutterCanvasSettings()

    var dataMimicConfig: DataMimicConfig
        get() = settings.dataMimicConfig
        set(value) {
            settings.dataMimicConfig = value
            Logging.info("Data mimic config: enabled=${value.enabled}, count=${value.itemCount}")
        }

    var matrixConfig: MatrixConfig
        get() = settings.matrixConfig
        set(value) {
            settings.matrixConfig = value
            Logging.info("Matrix config: enabled=${value.enabled}, tiles=${value.tileCount}")
        }

    var accessibilityConfig: AccessibilityConfig
        get() = settings.accessibilityConfig
        set(value) {
            settings.accessibilityConfig = value
            Logging.info("Accessibility config: textScale=${value.textScale}, highContrast=${value.highContrast}")
        }

    var lastDevicePreset: String
        get() = settings.lastDevicePreset
        set(value) {
            settings.lastDevicePreset = value
        }

    override fun getState(): FlutterCanvasSettings = settings

    override fun loadState(state: FlutterCanvasSettings) {
        XmlSerializerUtil.copyBean(state, settings)
        securityEnforcer.updatePolicy(settings.toSecurityPolicy())
    }

    fun getSecurityPolicy(): SecurityPolicy = settings.toSecurityPolicy()

    fun setSecurityPolicy(policy: SecurityPolicy) {
        settings.updateFromPolicy(policy)
        securityEnforcer.updatePolicy(policy)
        Logging.info("Security policy updated: ${policy.toDiagnosticSummary()}")
    }

    fun setPreviewPlan(plan: PreviewPlan) {
        currentPreviewPlan = plan
        Logging.info("Preview plan set: ${plan.id}")
    }

    fun setWidgetMetadata(metadata: WidgetMetadata) {
        currentMetadata = metadata
        Logging.info("Widget metadata updated: ${metadata.name}")
    }

    fun recordHistory(widgetName: String, filePath: String) {
        historyManager.addEntry(widgetName, filePath)
    }

    fun startPreviewSession(plan: PreviewPlan) {
        sessionManager.startSession(plan)
        recordHistory(plan.widgetCandidate.name, plan.widgetCandidate.filePath)
    }

    fun dispose() {
        Logging.info("Disposing FlutterCanvasProjectService for: ${project.name}")
        runtimeManager.disposeRuntime()
        sessionManager.endCurrentSession()
        currentPreviewPlan = null
        currentMetadata = null
    }

    companion object {
        fun getInstance(project: Project): FlutterCanvasProjectService {
            return project.service()
        }
    }
}

class FlutterCanvasSettings {
    @OptionTag("dataMimicConfig")
    var dataMimicConfig: DataMimicConfig = DataMimicConfig()

    @OptionTag("matrixConfig")
    var matrixConfig: MatrixConfig = MatrixConfig()

    @OptionTag("accessibilityConfig")
    var accessibilityConfig: AccessibilityConfig = AccessibilityConfig()

    @OptionTag("lastDevicePreset")
    var lastDevicePreset: String = "pixel_8"

    @OptionTag("allowNetwork")
    var allowNetwork: Boolean = false

    @OptionTag("allowTelemetry")
    var allowTelemetry: Boolean = false

    @OptionTag("allowExternalBrowser")
    var allowExternalBrowser: Boolean = true

    @OptionTag("allowEnvironmentPassthrough")
    var allowEnvironmentPassthrough: Boolean = false

    @OptionTag("allowAiAssistance")
    var allowAiAssistance: Boolean = false

    @OptionTag("allowGeneratedCodePromotion")
    var allowGeneratedCodePromotion: Boolean = false

    @OptionTag("previewSandboxEnabled")
    var previewSandboxEnabled: Boolean = true

    @OptionTag("auditLogEnabled")
    var auditLogEnabled: Boolean = true

    @OptionTag("allowedEnvVars")
    var allowedEnvVars: String = ""

    fun toSecurityPolicy(): SecurityPolicy = SecurityPolicy(
        allowNetwork = allowNetwork,
        allowTelemetry = allowTelemetry,
        allowExternalBrowser = allowExternalBrowser,
        allowEnvironmentPassthrough = allowEnvironmentPassthrough,
        allowAiAssistance = allowAiAssistance,
        allowGeneratedCodePromotion = allowGeneratedCodePromotion,
        previewSandboxEnabled = previewSandboxEnabled,
        auditLogEnabled = auditLogEnabled,
        allowedEnvVars = allowedEnvVars.split(",").map { it.trim() }.filter { it.isNotBlank() },
    )

    fun updateFromPolicy(policy: SecurityPolicy) {
        allowNetwork = policy.allowNetwork
        allowTelemetry = policy.allowTelemetry
        allowExternalBrowser = policy.allowExternalBrowser
        allowEnvironmentPassthrough = policy.allowEnvironmentPassthrough
        allowAiAssistance = policy.allowAiAssistance
        allowGeneratedCodePromotion = policy.allowGeneratedCodePromotion
        previewSandboxEnabled = policy.previewSandboxEnabled
        auditLogEnabled = policy.auditLogEnabled
        allowedEnvVars = policy.allowedEnvVars.joinToString(",")
    }
}
