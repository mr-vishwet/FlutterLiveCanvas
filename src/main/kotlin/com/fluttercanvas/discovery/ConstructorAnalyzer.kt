package com.fluttercanvas.discovery

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiManager
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.*
import com.fluttercanvas.generation.SampleValueGenerator
import com.fluttercanvas.preview.ConstructorPlan
import com.fluttercanvas.preview.InstantiationStatus
import com.fluttercanvas.preview.ParameterInstantiationPlan

class ConstructorAnalyzer(
    private val typeResolver: TypeResolver = TypeResolver(),
    private val modelAnalyzer: ModelAnalyzer = ModelAnalyzer(typeResolver),
) {

    fun analyze(project: Project, file: VirtualFile, candidate: WidgetCandidate): ConstructorPlan {
        val psiManager = PsiManager.getInstance(project)
        val psiFile = psiManager.findFile(file)

        if (psiFile !is DartFile) {
            return ConstructorPlan(
                status = InstantiationStatus.Blocked,
                primaryConstructor = candidate.name,
                parameters = emptyList(),
                requiresUserInput = false,
                warnings = listOf("Not a Dart file"),
            )
        }

        val classDefinitions = PsiTreeUtil.collectElementsOfType(psiFile, DartClassDefinition::class.java)
        val targetClass = classDefinitions.firstOrNull { it.name == candidate.name } ?: return ConstructorPlan(
            status = InstantiationStatus.Blocked,
            primaryConstructor = candidate.name,
            parameters = emptyList(),
            requiresUserInput = false,
            warnings = listOf("Class definition not found: ${candidate.name}"),
        )

        return analyzeClass(project, file, targetClass, candidate)
    }

    private fun analyzeClass(
        project: Project,
        sourceFile: VirtualFile,
        dartClass: DartClass,
        candidate: WidgetCandidate,
    ): ConstructorPlan {
        val warnings = mutableListOf<String>()
        val params = mutableListOf<ParameterInstantiationPlan>()

        val paramLists = PsiTreeUtil.collectElementsOfType(dartClass, DartFormalParameterList::class.java)
        val primaryParams = paramLists.firstOrNull() ?: return ConstructorPlan(
            status = InstantiationStatus.AutoInstantiable,
            primaryConstructor = candidate.name,
            parameters = emptyList(),
            requiresUserInput = false,
            warnings = emptyList(),
        )

        for (normalParam in primaryParams.normalFormalParameterList) {
            val rawText = normalParam.text.trim()
            // Skip super.* parameters (e.g. super.key) — handled by framework
            if (rawText.startsWith("super.")) continue
            val name = normalParam.findComponentName()?.name
                ?: rawText.substringAfter("this.").split(Regex("[^a-zA-Z0-9_]")).firstOrNull { it.isNotBlank() }
                ?: continue
            val dartType = PsiTreeUtil.getChildOfType(normalParam, DartType::class.java)
            val typeText = dartType?.text?.trim() ?: inferTypeFromThisParam(rawText, dartClass, name)
            // Skip Key parameters
            if (typeText == "Key" || typeText == "Key?") continue
            val plan = classifyParameter(project, sourceFile, name, typeText, isRequired = true, hasDefault = false, isNamed = false)
            params.add(plan)
        }
        for (defaultParam in primaryParams.optionalFormalParameters?.defaultFormalNamedParameterList.orEmpty()) {
            val normalParam = defaultParam.normalFormalParameter ?: continue
            val rawText = normalParam.text.trim()
            // Skip super.* parameters (e.g. super.key) — handled by framework
            if (rawText.startsWith("super.")) continue
            val name = normalParam.findComponentName()?.name
                ?: rawText.substringAfter("this.").split(Regex("[^a-zA-Z0-9_]")).firstOrNull { it.isNotBlank() }
                ?: continue
            val dartType = PsiTreeUtil.getChildOfType(normalParam, DartType::class.java)
            val typeText = dartType?.text?.trim() ?: inferTypeFromThisParam(rawText, dartClass, name)
            // Skip Key parameters
            if (typeText == "Key" || typeText == "Key?") continue
            val hasDefault = defaultParam.expression != null
            val plan = classifyParameter(project, sourceFile, name, typeText, !hasDefault, hasDefault, isNamed = true)
            params.add(plan)
        }

        val blocked = params.filter { it.isRequired && !it.hasDefault && it.suggestedValue == null && !it.isModel }
        val guided = params.filter {
            it.isRequired && !it.hasDefault && (it.suggestedValue != null || it.isModel)
        }
        val recursive = params.filter { it.isModel }
        val autoWithDefault = params.filter { it.hasDefault || !it.isRequired }

        val status = when {
            blocked.isNotEmpty() -> InstantiationStatus.Blocked
            guided.isNotEmpty() && recursive.any { it.recursiveChildren.isNotEmpty() } ->
                InstantiationStatus.RecursiveInstantiable
            guided.isNotEmpty() -> InstantiationStatus.GuidedInstantiable
            autoWithDefault.size == params.size && params.isNotEmpty() ->
                InstantiationStatus.AutoInstantiableWithDefault
            else -> InstantiationStatus.AutoInstantiable
        }

        if (blocked.isNotEmpty()) {
            warnings.add("Unsatisfiable params: ${blocked.joinToString { "${it.name}: ${it.type}" }}")
        }
        if (recursive.isNotEmpty()) {
            warnings.add("Model types detected: ${recursive.joinToString { "${it.name}: ${it.type}" }}")
        }

        return ConstructorPlan(
            status = status,
            primaryConstructor = candidate.name,
            parameters = params,
            requiresUserInput = guided.isNotEmpty() || blocked.isNotEmpty(),
            warnings = warnings,
        )
    }

    private fun classifyParameter(
        project: Project,
        sourceFile: VirtualFile,
        name: String,
        typeText: String,
        isRequired: Boolean,
        hasDefault: Boolean,
        isNamed: Boolean,
    ): ParameterInstantiationPlan {
        val isUserModel = typeResolver.isUserDefinedType(project, typeText, sourceFile)

        if (isUserModel) {
            val modelResult = modelAnalyzer.analyzeModelType(project, typeText, sourceFile)
            val suggestedValue = if (modelResult.canAutoInstantiate && modelResult.fields.isNotEmpty()) {
                generateModelInstantiation(typeText, modelResult.fields)
            } else {
                SampleValueGenerator.forType(typeText, name)
            }

            return ParameterInstantiationPlan(
                name = name,
                type = typeText,
                isRequired = isRequired,
                hasDefault = hasDefault,
                suggestedValue = suggestedValue,
                isModel = true,
                isNamed = isNamed,
                paramHints = listOf("User-defined model type — auto-resolved fields: ${modelResult.fields.size}"),
                recursiveChildren = modelResult.fields,
            )
        }

        val suggestedValue = SampleValueGenerator.forType(typeText, name)
        val hints = buildHintList(typeText, name, suggestedValue)

        return ParameterInstantiationPlan(
            name = name,
            type = typeText,
            isRequired = isRequired,
            hasDefault = hasDefault,
            suggestedValue = suggestedValue,
            isNamed = isNamed,
            paramHints = hints,
        )
    }

    private fun generateModelInstantiation(className: String, fields: List<ParameterInstantiationPlan>): String {
        val fieldArgs = fields.joinToString(", ") { field ->
            val value = field.suggestedValue ?: SampleValueGenerator.forType(field.type, field.name) ?: "null"
            "${field.name}: $value"
        }
        return "$className($fieldArgs)"
    }

    private fun inferTypeFromThisParam(rawText: String, dartClass: DartClass, paramName: String): String {
        if (!rawText.contains("this.")) return "dynamic"
        val fields = PsiTreeUtil.collectElementsOfType(dartClass, DartVarAccessDeclaration::class.java)
        val matchingField = fields.firstOrNull { it.componentName.name == paramName }
        val dartType = matchingField?.let { PsiTreeUtil.getChildOfType(it, DartType::class.java) }
        return dartType?.text?.trim() ?: "dynamic"
    }

    private fun buildHintList(type: String, name: String, suggestedValue: String?): List<String> {
        val hints = mutableListOf<String>()
        when {
            type.contains("Function") || type.contains("Callback") ->
                hints.add("Callback parameter — stub generated in adapter")
            type == "BuildContext" ->
                hints.add("BuildContext is provided by the framework")
            type == "Key" || type == "Key?" ->
                hints.add("Key parameter — using super.key")
            type == "Widget" || type == "Widget?" ->
                hints.add("Widget child — using SizedBox.shrink() placeholder")
            suggestedValue == null && !TypeResolver.BUILT_IN_TYPES.contains(type) ->
                hints.add("Unknown type: $type — provide a value manually")
            suggestedValue != null ->
                hints.add("Generated sample: $suggestedValue")
        }
        return hints
    }
}
