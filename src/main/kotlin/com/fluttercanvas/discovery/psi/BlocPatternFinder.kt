package com.fluttercanvas.discovery.psi

import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.*
import com.fluttercanvas.preview.FrameworkType
import com.fluttercanvas.preview.WrapperRequirement

class BlocPatternFinder : DependencyPatternFinder {

    override val frameworkType: FrameworkType = FrameworkType.Bloc

    override fun findPatterns(buildMethodText: String, buildMethod: DartMethodDeclaration): List<WrapperRequirement> {
        val requirements = mutableListOf<WrapperRequirement>()
        val text = buildMethodText

        findPatternMatches(text, DependencyPatternFinder.BLOC_PATTERNS, FrameworkType.Bloc, requirements)

        val classTypes = PsiTreeUtil.collectElementsOfType(buildMethod, DartType::class.java)
        for (type in classTypes) {
            val typeText = type.text
            when {
                typeText.matches(Regex("""Bloc(Provider|Builder|Listener|Consumer|Selector)<(\w+),\s*\w+>""")) -> {
                    val blocType = typeText.substringAfter("<").substringBefore(",").trim()
                    val widgetType = typeText.substringBefore("<")
                    requirements.add(
                        WrapperRequirement(
                            framework = FrameworkType.Bloc,
                            typeName = blocType,
                            description = "$widgetType<$blocType, ...>",
                            sourceLine = type.textOffset,
                        )
                    )
                }
                typeText.matches(Regex("""MultiBlocProvider""")) -> {
                    requirements.add(
                        WrapperRequirement(
                            framework = FrameworkType.Bloc,
                            typeName = "MultiBlocProvider",
                            description = "MultiBlocProvider detected",
                            sourceLine = type.textOffset,
                        )
                    )
                }
            }
        }

        val refExprs = PsiTreeUtil.collectElementsOfType(buildMethod, DartReferenceExpression::class.java)
        for (expr in refExprs) {
            val exprText = expr.text
            if (exprText.matches(Regex("""context\.(read|watch)<(\w+)>"""))) {
                val typeName = exprText.substringAfter("<").substringBefore(">")
                val existing = requirements.any { it.typeName == typeName && it.framework == FrameworkType.Bloc }
                if (!existing) {
                    requirements.add(
                        WrapperRequirement(
                            framework = FrameworkType.Bloc,
                            typeName = typeName,
                            description = "context.${exprText.substringAfter(".").substringBefore("<")}<$typeName>",
                            sourceLine = expr.textOffset,
                        )
                    )
                }
            }
        }

        return requirements.distinctBy { it.typeName + it.framework.name }
    }
}
