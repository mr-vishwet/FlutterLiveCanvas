package com.fluttercanvas.discovery

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiManager
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.*
import com.fluttercanvas.core.Logging
import com.fluttercanvas.discovery.psi.*
import com.fluttercanvas.preview.*

class DependencyResolver {

    private val finders: List<DependencyPatternFinder> = listOf(
        ProviderPatternFinder(),
        RiverpodPatternFinder(),
        BlocPatternFinder(),
        GetItPatternFinder(),
        NavigatorPatternFinder(),
    )

    fun resolve(project: Project, file: VirtualFile, candidate: WidgetCandidate): DependencyPlan {
        val psiManager = PsiManager.getInstance(project)
        val psiFile = psiManager.findFile(file)

        if (psiFile !is DartFile) {
            return emptyPlan("Not a Dart file")
        }

        val buildMethod = findBuildMethod(psiFile, candidate.name)
        if (buildMethod == null) {
            return emptyPlan("No build method found for ${candidate.name}")
        }

        val buildMethodText = buildMethod.text
        val wrappers = mutableListOf<WrapperRequirement>()
        val unsupported = mutableListOf<UnsupportedRequirement>()

        for (finder in finders) {
            try {
                val found = finder.findPatterns(buildMethodText, buildMethod)
                wrappers.addAll(found)
            } catch (e: Exception) {
                Logging.warn("${finder::class.simpleName} failed: ${e.message}")
            }
        }

        val providerCount = wrappers.count { it.framework == FrameworkType.Provider }
        val blocCount = wrappers.count { it.framework == FrameworkType.Bloc }
        val riverpodCount = wrappers.count { it.framework == FrameworkType.Riverpod }
        val getItCount = wrappers.count { it.framework == FrameworkType.GetIt }

        val confidence = when {
            providerCount > 2 || blocCount > 2 -> ConfidenceLevel.High
            providerCount > 0 || blocCount > 0 -> ConfidenceLevel.High
            riverpodCount > 0 || getItCount > 0 -> ConfidenceLevel.Medium
            else -> ConfidenceLevel.Low
        }

        return DependencyPlan(
            wrappers = wrappers.distinctBy { it.typeName + it.framework.name },
            unsupportedRequirements = unsupported,
            confidence = confidence,
        )
    }

    private fun findBuildMethod(psiFile: DartFile, className: String): DartMethodDeclaration? {
        val classDefs = PsiTreeUtil.collectElementsOfType(psiFile, DartClassDefinition::class.java)
        val targetClass = classDefs.firstOrNull { it.name == className } ?: return null

        val methods = PsiTreeUtil.collectElementsOfType(targetClass, DartMethodDeclaration::class.java)
        return methods.firstOrNull { it.name == "build" }
    }

    private fun emptyPlan(reason: String): DependencyPlan {
        Logging.warn("DependencyResolver: $reason")
        return DependencyPlan(
            wrappers = emptyList(),
            unsupportedRequirements = emptyList(),
            confidence = ConfidenceLevel.Low,
        )
    }
}
