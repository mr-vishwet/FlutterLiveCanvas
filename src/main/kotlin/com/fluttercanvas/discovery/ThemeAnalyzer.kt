package com.fluttercanvas.discovery

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiManager
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.*
import com.fluttercanvas.core.Logging

data class ThemeInfo(
    val hasMaterialApp: Boolean = false,
    val hasCustomTheme: Boolean = false,
    val colorSchemeSeed: String? = null,
    val brightness: String = "light",
    val fontFamily: String? = null,
    val useMaterial3: Boolean = true,
    val themeExtensions: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
)

class ThemeAnalyzer {

    fun analyze(project: Project, file: VirtualFile, candidate: WidgetCandidate): ThemeInfo {
        val psiManager = PsiManager.getInstance(project)
        val psiFile = psiManager.findFile(file)

        if (psiFile !is DartFile) {
            return ThemeInfo(warnings = listOf("Not a Dart file"))
        }

        val projectFile = findProjectMainFile(project)
        val projectPsi = if (projectFile != null) psiManager.findFile(projectFile) else null

        val analyzer = if (projectPsi is DartFile) {
            analyzeFileForThemes(projectPsi)
        } else {
            analyzeFileForThemes(psiFile)
        }

        return analyzer
    }

    private fun analyzeFileForThemes(psiFile: DartFile): ThemeInfo {
        val warnings = mutableListOf<String>()
        var colorSchemeSeed: String? = null
        var brightness = "light"
        var fontFamily: String? = null
        var useMaterial3 = true
        val themeExtensions = mutableListOf<String>()

        val classDefs = PsiTreeUtil.collectElementsOfType(psiFile, DartClassDefinition::class.java)
        for (classDef in classDefs) {
            val methods = PsiTreeUtil.collectElementsOfType(classDef, DartMethodDeclaration::class.java)
            for (method in methods) {
                if (method.name == "build") {
                    val methodText = method.text

                    if (methodText.contains("MaterialApp")) {
                        val themeSection = extractThemeSection(methodText)
                        if (themeSection != null) {
                            val seedMatch = Regex("""colorSchemeSeed\s*:\s*(Colors\.\w+)""").find(themeSection)
                            if (seedMatch != null) {
                                colorSchemeSeed = seedMatch.groupValues[1]
                            }

                            val brightnessMatch = Regex("""brightness\s*:\s*(Brightness\.\w+)""").find(themeSection)
                            if (brightnessMatch != null) {
                                brightness = brightnessMatch.groupValues[1]
                            }

                            val fontMatch = Regex("""fontFamily\s*:\s*['\"]([\w\s-]+)['\"]""").find(themeSection)
                            if (fontMatch != null) {
                                fontFamily = fontMatch.groupValues[1]
                            }

                            val m3Match = Regex("""useMaterial3\s*:\s*(true|false)""").find(themeSection)
                            if (m3Match != null) {
                                useMaterial3 = m3Match.groupValues[1] == "true"
                            }

                            val extMatches = Regex("""ThemeExtension<(\w+)>""").findAll(themeSection)
                            for (extMatch in extMatches) {
                                themeExtensions.add(extMatch.groupValues[1])
                            }
                        }
                    }

                    if (methodText.contains("Theme.of(context)") || methodText.contains("Theme.of(context)")) {
                        warnings.add("Widget uses Theme.of(context) — preview may need custom theme")
                    }
                }
            }
        }

        return ThemeInfo(
            hasMaterialApp = true,
            hasCustomTheme = colorSchemeSeed != null || fontFamily != null,
            colorSchemeSeed = colorSchemeSeed,
            brightness = brightness,
            fontFamily = fontFamily,
            useMaterial3 = useMaterial3,
            themeExtensions = themeExtensions,
            warnings = warnings,
        )
    }

    private fun extractThemeSection(text: String): String? {
        val materialAppStart = text.indexOf("MaterialApp(")
        if (materialAppStart < 0) return null

        var depth = 0
        var start = materialAppStart + "MaterialApp".length
        for (i in start until text.length) {
            when (text[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0) {
                        return text.substring(start + 1, i)
                    }
                }
            }
        }
        return null
    }

    private fun findProjectMainFile(project: Project): VirtualFile? {
        val basePath = project.basePath ?: return null
        val candidates = listOf(
            "$basePath/lib/main.dart",
            "$basePath/lib/app.dart",
            "$basePath/lib/src/main.dart",
        )
        for (path in candidates) {
            val file = com.intellij.openapi.vfs.LocalFileSystem.getInstance().findFileByPath(path)
            if (file != null) return file
        }
        return null
    }
}
