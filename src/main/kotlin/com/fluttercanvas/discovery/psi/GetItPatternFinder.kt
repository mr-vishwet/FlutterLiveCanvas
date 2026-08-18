package com.fluttercanvas.discovery.psi

import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.*
import com.fluttercanvas.preview.FrameworkType
import com.fluttercanvas.preview.WrapperRequirement

class GetItPatternFinder : DependencyPatternFinder {

    override val frameworkType: FrameworkType = FrameworkType.GetIt

    override fun findPatterns(buildMethodText: String, buildMethod: DartMethodDeclaration): List<WrapperRequirement> {
        val requirements = mutableListOf<WrapperRequirement>()
        val text = buildMethodText

        findPatternMatches(text, DependencyPatternFinder.GETIT_PATTERNS, FrameworkType.GetIt, requirements)

        val refExprs = PsiTreeUtil.collectElementsOfType(buildMethod, DartReferenceExpression::class.java)
        for (expr in refExprs) {
            val exprText = expr.text
            when {
                exprText.matches(Regex("""GetIt\.I<(\w+)>""")) -> {
                    val typeName = exprText.substringAfter("<").substringBefore(">")
                    requirements.add(
                        WrapperRequirement(
                            framework = FrameworkType.GetIt,
                            typeName = typeName,
                            description = "GetIt.I<$typeName>",
                            sourceLine = expr.textOffset,
                        )
                    )
                }
                exprText.matches(Regex("""sl<(\w+)>""")) -> {
                    val typeName = exprText.substringAfter("<").substringBefore(">")
                    requirements.add(
                        WrapperRequirement(
                            framework = FrameworkType.GetIt,
                            typeName = typeName,
                            description = "sl<$typeName>",
                            sourceLine = expr.textOffset,
                        )
                    )
                }
                exprText.matches(Regex("""GetIt\.instance\.get<(\w+)>""")) -> {
                    val typeName = exprText.substringAfter("<").substringBefore(">")
                    requirements.add(
                        WrapperRequirement(
                            framework = FrameworkType.GetIt,
                            typeName = typeName,
                            description = "GetIt.instance.get<$typeName>",
                            sourceLine = expr.textOffset,
                        )
                    )
                }
            }
        }

        return requirements.distinctBy { it.typeName + it.framework.name }
    }
}
