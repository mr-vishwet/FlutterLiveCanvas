package com.fluttercanvas.ai

import com.fluttercanvas.preview.ParameterInstantiationPlan

class AiPromptBuilder {

    fun buildMockPrompt(
        widgetName: String,
        parameters: List<ParameterInstantiationPlan>,
        context: Map<String, String>,
    ): String {
        val paramDescriptions = parameters.joinToString("\n") { param ->
            val typeStr = param.type
            val defaultStr = if (param.hasDefault && param.suggestedValue != null) " (default: ${param.suggestedValue})" else ""
            val requiredStr = if (param.isRequired) " [required]" else ""
            "  - ${param.name}: $typeStr$defaultStr$requiredStr"
        }

        return """
Generate a mock widget for `$widgetName` in Dart/Flutter.

Constructor parameters:
$paramDescriptions

Requirements:
1. Use mocktail for mocking
2. Create a StatelessWidget that renders placeholder UI
3. Accept all constructor parameters
4. For provider/bloc/riverpod dependencies, create mock implementations
5. Provide realistic fallback values for all data types
6. Include proper imports

Context:
${context.entries.joinToString("\n") { "  - ${it.key}: ${it.value}" }}

Return Dart code only, no markdown code blocks.
""".trimIndent()
    }

    fun buildDependencyMockPrompt(
        widgetName: String,
        providerType: String,
        existingProviders: List<String>,
    ): String {
        return """
Generate a mock dependency injection setup for widget `$widgetName` that depends on `$providerType`.

Available providers: ${existingProviders.joinToString(", ")}

Requirements:
1. Create a mock implementation of `$providerType`
2. Provide a wrapper widget that injects the mock via Provider/Bloc/Riverpod
3. Use mocktail for mocking
4. Include realistic sample data
5. Return both the mock class and a wrapper widget

Return Dart code only, no markdown code blocks.
""".trimIndent()
    }
}
