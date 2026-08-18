package com.fluttercanvas.discovery.psi

import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.*
import com.fluttercanvas.preview.FrameworkType
import com.fluttercanvas.preview.WrapperRequirement

class RiverpodPatternFinder : DependencyPatternFinder {

    override val frameworkType: FrameworkType = FrameworkType.Riverpod

    override fun findPatterns(buildMethodText: String, buildMethod: DartMethodDeclaration): List<WrapperRequirement> {
        val requirements = mutableListOf<WrapperRequirement>()
        val text = buildMethodText

        findPatternMatches(text, DependencyPatternFinder.RIVERPOOD_PATTERNS, FrameworkType.Riverpod, requirements)

        val refExprs = PsiTreeUtil.collectElementsOfType(buildMethod, DartReferenceExpression::class.java)
        for (expr in refExprs) {
            val exprText = expr.text
            if (exprText.matches(Regex("""ref\.(watch|read|listen|notifier)\((\w+)\)"""))) {
                val accessMode = exprText.substringAfter(".").substringBefore("(")
                val providerName = exprText.substringAfter("(").substringBefore(")")
                requirements.add(
                    WrapperRequirement(
                        framework = FrameworkType.Riverpod,
                        typeName = providerName,
                        description = "ref.$accessMode($providerName)",
                        sourceLine = expr.textOffset,
                    )
                )
            }
        }

        val classDeclarations = PsiTreeUtil.collectElementsOfType(buildMethod.parent, DartClassDefinition::class.java)
        for (classDef in classDeclarations) {
            val extendsClause = classDef.superClass?.text ?: ""
            val mixins = classDef.mixinsList.joinToString("") { it.text }
            val fullSignature = "$extendsClause $mixins"

            if (fullSignature.contains("ConsumerWidget") || fullSignature.contains("ConsumerStatefulWidget")) {
                val existing = requirements.any { it.description.contains("ConsumerWidget") }
                if (!existing) {
                    requirements.add(
                        WrapperRequirement(
                            framework = FrameworkType.Riverpod,
                            typeName = "Ref",
                            description = "Riverpod ConsumerWidget — ref available",
                            sourceLine = classDef.textOffset,
                        )
                    )
                }
            }
        }

        return requirements.distinctBy { it.typeName + it.framework.name }
    }
}
