package com.fluttercanvas.preview

import com.fluttercanvas.discovery.ThemeInfo
import com.fluttercanvas.discovery.WidgetCandidate
import com.fluttercanvas.discovery.WidgetKind

data class PreviewPlan(
    val id: String,
    val widgetCandidate: WidgetCandidate,
    val description: String = "Preview plan",
    val constructorPlan: ConstructorPlan? = null,
    val dependencyPlan: DependencyPlan? = null,
    val listWidgets: List<ListWidgetInfo> = emptyList(),
    val dataMimicConfig: DataMimicConfig = DataMimicConfig(),
    val matrixConfig: MatrixConfig = MatrixConfig(),
    val accessibilityConfig: AccessibilityConfig = AccessibilityConfig(),
    val themeInfo: ThemeInfo? = null,
)

data class PreviewManifest(
    val widgetId: String,
    val widgetName: String,
    val sourcePath: String,
    val generatorVersion: String = "0.1.0",
    val schemaVersion: Int = 1,
    val variantDefaults: VariantConfig = VariantConfig(),
)

data class VariantConfig(
    val devicePreset: String = "pixel_8",
    val orientation: String = "portrait",
    val themeMode: String = "light",
    val locale: String = "en",
    val textScale: Double = 1.0,
    val statePreset: String = "default",
)

enum class InstantiationStatus {
    AutoInstantiable,
    AutoInstantiableWithDefault,
    RecursiveInstantiable,
    GuidedInstantiable,
    Blocked,
}

data class ConstructorPlan(
    val status: InstantiationStatus,
    val primaryConstructor: String,
    val parameters: List<ParameterInstantiationPlan>,
    val requiresUserInput: Boolean,
    val warnings: List<String>,
)

data class ParameterInstantiationPlan(
    val name: String,
    val type: String,
    val isRequired: Boolean,
    val hasDefault: Boolean,
    val suggestedValue: String?,
    val resolvedType: String? = null,
    val isModel: Boolean = false,
    val isNamed: Boolean = true,
    val paramHints: List<String> = emptyList(),
    val recursiveChildren: List<ParameterInstantiationPlan> = emptyList(),
)

data class DependencyPlan(
    val wrappers: List<WrapperRequirement>,
    val unsupportedRequirements: List<UnsupportedRequirement>,
    val confidence: ConfidenceLevel,
)

data class WrapperRequirement(
    val framework: FrameworkType,
    val typeName: String,
    val description: String,
    val resolvedTypeName: String? = null,
    val sourceLine: Int? = null,
)

data class UnsupportedRequirement(
    val apiType: String,
    val reason: String,
)

enum class FrameworkType {
    Provider,
    Riverpod,
    Bloc,
    GetIt,
    Navigator,
    Localization,
    Theme,
}

enum class ConfidenceLevel {
    High,
    Medium,
    Low,
}

data class ListWidgetInfo(
    val type: ListWidgetType,
    val variableName: String? = null,
    val itemWidgetName: String? = null,
    val itemCount: Int = 10,
    val crossAxisCount: Int? = null,
)

enum class ListWidgetType {
    ListView,
    GridView,
}

data class DataMimicConfig(
    val enabled: Boolean = true,
    val itemCount: Int = 10,
)

data class WidgetMetadata(
    val name: String,
    val kind: WidgetKind,
    val listViews: List<ListWidgetInfo> = emptyList(),
    val gridViews: List<ListWidgetInfo> = emptyList(),
    val constructorParams: List<ParameterInstantiationPlan> = emptyList(),
    val dependencies: List<WrapperRequirement> = emptyList(),
    val totalChildren: Int = 0,
)

data class GeneratedMock(
    val className: String,
    val mockClassName: String,
    val dartCode: String,
    val imports: List<String>,
)

data class GeneratedHarness(
    val manifestPath: String,
    val adapterPath: String,
    val entrypointPath: String,
    val appShellPath: String,
)
