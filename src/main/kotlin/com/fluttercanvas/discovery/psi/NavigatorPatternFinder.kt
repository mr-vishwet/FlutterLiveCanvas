package com.fluttercanvas.discovery.psi

import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.*
import com.fluttercanvas.preview.FrameworkType
import com.fluttercanvas.preview.WrapperRequirement

class NavigatorPatternFinder : DependencyPatternFinder {

    override val frameworkType: FrameworkType = FrameworkType.Navigator

    override fun findPatterns(buildMethodText: String, buildMethod: DartMethodDeclaration): List<WrapperRequirement> {
        val requirements = mutableListOf<WrapperRequirement>()
        val text = buildMethodText

        findPatternMatches(text, DependencyPatternFinder.NAVIGATOR_PATTERNS, FrameworkType.Navigator, requirements)

        val refExprs = PsiTreeUtil.collectElementsOfType(buildMethod, DartReferenceExpression::class.java)
        for (expr in refExprs) {
            val exprText = expr.text
            when {
                exprText.matches(Regex("""Navigator\.(push|pop|pushNamed|pushReplacement|pushAndRemoveUntil)""")) -> {
                    val method = exprText.substringAfter(".")
                    requirements.add(
                        WrapperRequirement(
                            framework = FrameworkType.Navigator,
                            typeName = method,
                            description = "Navigator.$method detected",
                            sourceLine = expr.textOffset,
                        )
                    )
                }
                exprText.matches(Regex("""context\.(push|pop|goRouter|pushNamed)""")) -> {
                    val method = exprText.substringAfter(".")
                    requirements.add(
                        WrapperRequirement(
                            framework = FrameworkType.Navigator,
                            typeName = method,
                            description = "context.$method detected",
                            sourceLine = expr.textOffset,
                        )
                    )
                }
            }
        }

        return requirements.distinctBy { it.typeName + it.framework.name }
    }
}
