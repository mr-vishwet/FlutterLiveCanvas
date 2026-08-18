package com.fluttercanvas.discovery

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiManager
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.DartClass
import com.jetbrains.lang.dart.psi.DartFile
import com.jetbrains.lang.dart.psi.DartClassDefinition

data class WidgetCandidate(
    val name: String,
    val filePath: String,
    val offset: Int,
    val widgetKind: WidgetKind,
    val score: Double,
    val constructorParams: List<String>,
)

enum class WidgetKind {
    StatelessWidget,
    StatefulWidget,
    ConsumerWidget,
    ConsumerStatefulWidget,
    HookWidget,
    HookConsumerWidget,
    Unknown
}

data class DiscoveryResult(
    val filePath: String,
    val candidates: List<WidgetCandidate>,
    val primary: WidgetCandidate?,
    val warnings: List<String>,
)

class WidgetDiscoveryService {

    fun discoverWidgets(
        project: Project,
        file: VirtualFile,
        caretOffset: Int,
    ): DiscoveryResult {
        val psiManager = PsiManager.getInstance(project)
        val psiFile = psiManager.findFile(file)

        if (psiFile !is DartFile) {
            return DiscoveryResult(
                filePath = file.path,
                candidates = emptyList(),
                primary = null,
                warnings = listOf("Not a Dart file: ${file.name}"),
            )
        }

        val warnings = mutableListOf<String>()
        val widgetClasses = mutableListOf<WidgetCandidate>()

        val classDefinitions = PsiTreeUtil.collectElementsOfType(psiFile, DartClassDefinition::class.java)
        for (classDef in classDefinitions) {
            val className = classDef.name ?: continue

            val widgetKind = detectWidgetKind(classDef)
            if (widgetKind == WidgetKind.Unknown) continue

            val params = extractConstructorParams(classDef)
            val score = scoreCandidate(
                className = className,
                widgetKind = widgetKind,
                caretOffset = caretOffset,
                classOffset = classDef.textOffset,
                paramCount = params.size,
                isPublic = true,
            )

            widgetClasses.add(
                WidgetCandidate(
                    name = className,
                    filePath = file.path,
                    offset = classDef.textOffset,
                    widgetKind = widgetKind,
                    score = score,
                    constructorParams = params,
                )
            )
        }

        if (widgetClasses.isEmpty()) {
            warnings.add("No previewable widgets found in ${file.name}")
        }

        val ranked = widgetClasses.sortedByDescending { it.score }
        return DiscoveryResult(
            filePath = file.path,
            candidates = ranked,
            primary = ranked.firstOrNull(),
            warnings = warnings,
        )
    }

    private fun detectWidgetKind(dartClass: DartClass): WidgetKind {
        val superClassNames = mutableListOf<String>()

        val superClass = dartClass.superClass
        if (superClass != null) {
            superClassNames.add(superClass.text)
        }
        for (interfaceType in dartClass.implementsList) {
            superClassNames.add(interfaceType.text)
        }
        for (mixinType in dartClass.mixinsList) {
            superClassNames.add(mixinType.text)
        }

        val classText = dartClass.text

        return when {
            superClassNames.any { it.contains("StatelessWidget") } || classText.contains("StatelessWidget") -> WidgetKind.StatelessWidget
            superClassNames.any { it.contains("StatefulWidget") } || classText.contains("StatefulWidget") -> WidgetKind.StatefulWidget
            superClassNames.any { it.contains("ConsumerWidget") } || classText.contains("ConsumerWidget") -> WidgetKind.ConsumerWidget
            superClassNames.any { it.contains("ConsumerStatefulWidget") } || classText.contains("ConsumerStatefulWidget") -> WidgetKind.ConsumerStatefulWidget
            superClassNames.any { it.contains("HookWidget") } || classText.contains("HookWidget") -> WidgetKind.HookWidget
            superClassNames.any { it.contains("HookConsumerWidget") } || classText.contains("HookConsumerWidget") -> WidgetKind.HookConsumerWidget
            classText.contains("Widget build(") -> WidgetKind.StatelessWidget
            else -> WidgetKind.Unknown
        }
    }

    private fun extractConstructorParams(dartClass: DartClass): List<String> {
        val params = mutableListOf<String>()
        val constructors = PsiTreeUtil.collectElementsOfType(dartClass, com.jetbrains.lang.dart.psi.DartFormalParameterList::class.java)
        for (paramList in constructors) {
            for (normalParam in paramList.normalFormalParameterList) {
                val name = normalParam.findComponentName()?.name
                if (name != null) params.add(name)
            }
            for (defaultParam in paramList.optionalFormalParameters?.defaultFormalNamedParameterList.orEmpty()) {
                val normalParam = defaultParam.normalFormalParameter ?: continue
                val name = normalParam.findComponentName()?.name
                if (name != null) params.add(name)
            }
        }
        return params.distinct()
    }

    private fun scoreCandidate(
        className: String,
        widgetKind: WidgetKind,
        caretOffset: Int,
        classOffset: Int,
        paramCount: Int,
        isPublic: Boolean,
    ): Double {
        var score = 10.0

        if (isPublic) score += 20.0
        if (paramCount == 0) score += 15.0
        if (paramCount <= 2) score += 5.0

        val distance = kotlin.math.abs(classOffset - caretOffset)
        if (distance < 500) score += 25.0 - (distance / 20.0)
        if (distance < 100) score += 10.0

        val inGeneratedFolder = className.contains("generated", ignoreCase = true)
        if (inGeneratedFolder) score -= 50.0

        return score.coerceAtLeast(0.0)
    }

    fun getWidgetBaseTypes(): List<String> {
        return listOf(
            "StatelessWidget",
            "StatefulWidget",
            "ConsumerWidget",
            "ConsumerStatefulWidget",
            "HookWidget",
            "HookConsumerWidget",
        )
    }
}
