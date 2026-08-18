package com.fluttercanvas.diagnostics

import com.fluttercanvas.core.Logging

enum class DiagnosticCode(
    val code: String,
    val severity: DiagnosticSeverity,
    val message: String,
) {
    MissingConstructorParam("MISSING_CONSTRUCTOR_PARAM", DiagnosticSeverity.Error, "Required constructor parameter missing"),
    MissingProvider("MISSING_PROVIDER", DiagnosticSeverity.Error, "Required provider not found in preview scope"),
    UnsupportedPlatformApi("UNSUPPORTED_PLATFORM_API", DiagnosticSeverity.Warning, "Widget uses platform-specific API not available in preview"),
    AssetNotFound("ASSET_NOT_FOUND", DiagnosticSeverity.Warning, "Referenced asset not found in pubspec"),
    FontNotFound("FONT_NOT_FOUND", DiagnosticSeverity.Warning, "Referenced font family not declared in pubspec"),
    MissingTheme("MISSING_THEME", DiagnosticSeverity.Warning, "Custom theme not resolved — using Material 3 defaults"),
    ThemeExtensionMissing("THEME_EXTENSION_MISSING", DiagnosticSeverity.Warning, "ThemeExtension used but not available in preview"),
    MissingLocalization("MISSING_LOCALIZATION", DiagnosticSeverity.Info, "Localization delegates not configured in preview"),
    HotReloadRejected("HOT_RELOAD_REJECTED", DiagnosticSeverity.Warning, "Hot reload rejected — restart may be required"),
    CompileError("COMPILE_ERROR", DiagnosticSeverity.Error, "Generated preview harness failed to compile"),
    RuntimeDisconnected("RUNTIME_DISCONNECTED", DiagnosticSeverity.Error, "Preview runtime disconnected"),
    NetworkBlocked("NETWORK_BLOCKED", DiagnosticSeverity.Warning, "Network access blocked by security policy"),
    NoPreviewableWidget("NO_PREVIEWABLE_WIDGET", DiagnosticSeverity.Info, "No previewable widgets found"),
    WorkspaceNotDetected("WORKSPACE_NOT_DETECTED", DiagnosticSeverity.Info, "Flutter workspace not detected"),
    UnresolvedDependency("UNRESOLVED_DEPENDENCY", DiagnosticSeverity.Warning, "Unable to resolve dependency"),
    ListViewItemNotDetected("LIST_VIEW_ITEM_NOT_DETECTED", DiagnosticSeverity.Info, "Could not detect item widget type in list"),
    ParamNeedsGuidance("PARAM_NEEDS_GUIDANCE", DiagnosticSeverity.Info, "Parameter needs user-provided value"),
}

enum class DiagnosticSeverity {
    Info,
    Warning,
    Error,
}

data class DiagnosticEvent(
    val code: DiagnosticCode,
    val message: String? = null,
    val sourceLocation: String? = null,
    val fixActions: List<FixItAction> = emptyList(),
    val throwable: Throwable? = null,
)

data class FixItAction(
    val id: String,
    val label: String,
    val description: String,
)

class DiagnosticsEngine {
    private val diagnostics = mutableListOf<DiagnosticEvent>()

    fun report(event: DiagnosticEvent) {
        diagnostics.add(event)
        Logging.info("Diagnostic [${event.code.severity.name}] ${event.code.message}")
    }

    fun report(code: DiagnosticCode, message: String? = null, sourceLocation: String? = null) {
        val event = DiagnosticEvent(
            code = code,
            message = message ?: code.message,
            sourceLocation = sourceLocation,
            fixActions = getFixItActions(code),
        )
        report(event)
    }

    fun getDiagnostics(): List<DiagnosticEvent> = diagnostics.toList()

    fun clear() {
        diagnostics.clear()
    }

    fun getFixItActions(code: DiagnosticCode): List<FixItAction> {
        return when (code) {
            DiagnosticCode.MissingConstructorParam -> listOf(
                FixItAction("generate_default", "Generate default value", "Generate a sample value for this parameter"),
                FixItAction("open_setup_card", "Open setup card", "Open guided setup to provide a value"),
            )
            DiagnosticCode.MissingProvider -> listOf(
                FixItAction("generate_mock_provider", "Generate mock provider", "Generate a mock provider for preview"),
                FixItAction("wrap_with_provider", "Wrap with provider", "Generate MultiProvider wrapper in harness"),
            )
            DiagnosticCode.AssetNotFound -> listOf(
                FixItAction("add_to_pubspec", "Add asset to pubspec", "Add the missing asset path to pubspec.yaml"),
                FixItAction("replace_with_placeholder", "Replace with placeholder", "Use a placeholder color/sized box instead"),
            )
            DiagnosticCode.FontNotFound -> listOf(
                FixItAction("add_font_to_pubspec", "Add font to pubspec", "Add the font family and asset path to pubspec.yaml"),
                FixItAction("use_default_font", "Use default font", "Fall back to the default Material font"),
            )
            DiagnosticCode.MissingTheme -> listOf(
                FixItAction("use_material_defaults", "Use Material defaults", "Use Material 3 default theme"),
                FixItAction("generate_mock_theme", "Generate mock theme", "Generate a mocked ThemeData with detected color scheme"),
            )
            DiagnosticCode.ThemeExtensionMissing -> listOf(
                FixItAction("generate_theme_extension", "Generate ThemeExtension mock", "Generate a stub ThemeExtension for preview"),
                FixItAction("ignore_extension", "Ignore extension", "Skip ThemeExtension in preview"),
            )
            DiagnosticCode.MissingLocalization -> listOf(
                FixItAction("add_locale_delegates", "Add locale delegates", "Add AppLocalizations delegates to preview shell"),
                FixItAction("ignore_localization", "Ignore localization", "Use default locale without localization"),
            )
            DiagnosticCode.UnsupportedPlatformApi -> listOf(
                FixItAction("wrap_with_platform_check", "Wrap with platform check", "Use `if (kIsWeb)` guard"),
                FixItAction("mock_platform_channel", "Mock platform channel", "Create a mock platform channel for preview"),
            )
            DiagnosticCode.HotReloadRejected -> listOf(
                FixItAction("hot_restart", "Hot restart", "Force a full hot restart"),
                FixItAction("regenerate_harness", "Regenerate harness", "Regenerate the preview harness"),
            )
            DiagnosticCode.CompileError -> listOf(
                FixItAction("regenerate_fix", "Regenerate harness", "Regenerate the preview harness with fixes"),
                FixItAction("open_logs", "Open build logs", "Open the build output to inspect the error"),
            )
            DiagnosticCode.RuntimeDisconnected -> listOf(
                FixItAction("restart_runtime", "Restart runtime", "Restart the Flutter preview runtime"),
                FixItAction("reconnect", "Reconnect", "Attempt to reconnect to the runtime"),
            )
            DiagnosticCode.NetworkBlocked -> listOf(
                FixItAction("allow_network", "Allow network", "Update security policy to allow network access"),
            )
            DiagnosticCode.NoPreviewableWidget -> listOf(
                FixItAction("scan_again", "Scan again", "Rescan the file for widget classes"),
            )
            DiagnosticCode.WorkspaceNotDetected -> listOf(
                FixItAction("open_flutter_project", "Open Flutter project", "Open a Flutter project to enable preview"),
            )
            DiagnosticCode.UnresolvedDependency -> listOf(
                FixItAction("generate_mock", "Generate mock", "Generate a mock implementation for preview"),
                FixItAction("open_setup_card", "Open setup card", "Open guided setup to configure dependency"),
            )
            DiagnosticCode.ListViewItemNotDetected -> listOf(
                FixItAction("generate_generic_list", "Generate generic list", "Generate a generic ListTile-based preview"),
            )
            DiagnosticCode.ParamNeedsGuidance -> listOf(
                FixItAction("open_setup_card", "Open setup card", "Open guided setup to provide parameter values"),
            )
        }
    }
}
