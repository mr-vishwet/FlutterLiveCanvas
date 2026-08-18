package com.fluttercanvas.discovery

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.fluttercanvas.generation.SampleValueGenerator
import com.fluttercanvas.preview.InstantiationStatus
import com.fluttercanvas.preview.ParameterInstantiationPlan

class ModelAnalyzer(private val typeResolver: TypeResolver = TypeResolver()) {

    fun analyzeModelType(
        project: Project,
        typeText: String,
        sourceFile: VirtualFile,
        depth: Int = 0,
    ): ModelAnalysisResult {
        if (depth > MAX_RECURSION_DEPTH) {
            return ModelAnalysisResult(
                canAutoInstantiate = false,
                fields = emptyList(),
                warnings = listOf("Max recursion depth reached for $typeText"),
            )
        }

        val resolved = typeResolver.resolveType(project, typeText, sourceFile)
        if (resolved == null) {
            val sample = SampleValueGenerator.forType(typeText)
            return ModelAnalysisResult(
                canAutoInstantiate = sample != null,
                isBuiltIn = true,
                fields = emptyList(),
                suggestedValue = sample,
            )
        }

        val fields = mutableListOf<ParameterInstantiationPlan>()
        val warnings = mutableListOf<String>()

        for (field in resolved.fields) {
            val isModelField = typeResolver.isUserDefinedType(project, field.type, sourceFile)
            val suggestedValue: String?
            val recursiveChildren: List<ParameterInstantiationPlan>

            if (isModelField) {
                val nested = analyzeModelType(project, field.type, sourceFile, depth + 1)
                suggestedValue = nested.suggestedValue
                recursiveChildren = nested.fields
                if (nested.warnings.isNotEmpty()) {
                    warnings.addAll(nested.warnings)
                }
            } else {
                suggestedValue = SampleValueGenerator.forType(field.type, field.name)
                recursiveChildren = emptyList()
            }

            val paramHint = generateHint(field.name, field.type, suggestedValue)

            fields.add(
                ParameterInstantiationPlan(
                    name = field.name,
                    type = field.type,
                    isRequired = field.isRequired,
                    hasDefault = field.hasDefault,
                    suggestedValue = suggestedValue,
                    isModel = isModelField,
                    paramHints = if (paramHint != null) listOf(paramHint) else emptyList(),
                    recursiveChildren = recursiveChildren,
                )
            )
        }

        val blockedFields = fields.filter {
            it.isRequired && !it.hasDefault && it.suggestedValue == null && !it.isModel
        }
        val guidedFields = fields.filter {
            it.isRequired && !it.hasDefault && (it.suggestedValue != null || it.isModel)
        }

        if (blockedFields.isNotEmpty()) {
            warnings.add("Unsatisfiable fields in $typeText: ${blockedFields.joinToString { "${it.name}: ${it.type}" }}")
        }

        return ModelAnalysisResult(
            canAutoInstantiate = blockedFields.isEmpty(),
            className = resolved.className,
            fields = fields,
            warnings = warnings,
            suggestedValue = if (blockedFields.isEmpty()) null else null,
        )
    }

    private fun generateHint(name: String, type: String, suggestedValue: String?): String? {
        return when {
            type.contains("Function") || type.contains("Callback") ->
                "This is a callback — ${if (suggestedValue != null) "a stub is generated" else "provide implementation"}"
            suggestedValue == null && type in TypeResolver.BUILT_IN_TYPES ->
                "Could not generate default for $type"
            suggestedValue != null ->
                "Generated sample: $suggestedValue"
            else -> null
        }
    }

    data class ModelAnalysisResult(
        val canAutoInstantiate: Boolean = false,
        val isBuiltIn: Boolean = false,
        val className: String? = null,
        val fields: List<ParameterInstantiationPlan> = emptyList(),
        val warnings: List<String> = emptyList(),
        val suggestedValue: String? = null,
    )

    companion object {
        const val MAX_RECURSION_DEPTH = 3
    }
}
