package com.fluttercanvas.discovery.psi

import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.*
import com.fluttercanvas.preview.FrameworkType
import com.fluttercanvas.preview.WrapperRequirement

class ProviderPatternFinder : DependencyPatternFinder {

    override val frameworkType: FrameworkType = FrameworkType.Provider

    override fun findPatterns(buildMethodText: String, buildMethod: DartMethodDeclaration): List<WrapperRequirement> {
        val requirements = mutableListOf<WrapperRequirement>()
        val text = buildMethodText

        findPatternMatches(text, DependencyPatternFinder.PROVIDER_PATTERNS, FrameworkType.Provider, requirements)

        val expressions = PsiTreeUtil.collectElementsOfType(buildMethod, DartReferenceExpression::class.java)
        for (expr in expressions) {
            val exprText = expr.text
            when {
                exprText.matches(Regex("""Provider\.of<(\w+)>""")) -> {
                    val typeName = exprText.substringAfter("<").substringBefore(">")
                    requirements.add(
                        WrapperRequirement(
                            framework = FrameworkType.Provider,
                            typeName = typeName,
                            description = "Provider.of<$typeName>",
                            sourceLine = expr.textOffset,
                        )
                    )
                }
                exprText.matches(Regex("""context\.(read|watch)<(\w+)>""")) -> {
                    val accessMode = exprText.substringAfter(".").substringBefore("<")
                    val typeName = exprText.substringAfter("<").substringBefore(">")
                    requirements.add(
                        WrapperRequirement(
                            framework = FrameworkType.Provider,
                            typeName = typeName,
                            description = "context.$accessMode<$typeName>",
                            sourceLine = expr.textOffset,
                        )
                    )
                }
            }
        }

        val classTypes = PsiTreeUtil.collectElementsOfType(buildMethod, DartType::class.java)
        for (type in classTypes) {
            val typeText = type.text
            if (typeText.matches(Regex("""Consumer<\w+>"""))) {
                val typeName = typeText.substringAfter("<").substringBefore(">")
                requirements.add(
                    WrapperRequirement(
                        framework = FrameworkType.Provider,
                        typeName = typeName,
                        description = "Consumer<$typeName>",
                        sourceLine = type.textOffset,
                    )
                )
            }
        }

        return requirements.distinctBy { it.typeName + it.framework.name }
    }
}
