package com.fluttercanvas.discovery

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiManager
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.*
import com.fluttercanvas.core.Logging

data class AssetDiagnostic(
    val type: AssetDiagnosticType,
    val assetPath: String,
    val message: String,
)

enum class AssetDiagnosticType {
    ImageAsset,
    FontFamily,
    AssetPath,
}

data class AssetAnalysis(
    val declaredAssets: List<String>,
    val declaredFonts: List<FontDeclaration>,
    val referencedAssets: List<String>,
    val missingAssets: List<String>,
    val missingFonts: List<String>,
    val warnings: List<String>,
)

data class FontDeclaration(
    val family: String,
    val files: List<String>,
)

class AssetAnalyzer {

    fun analyze(project: Project, file: VirtualFile, candidate: WidgetCandidate): AssetAnalysis {
        val basePath = project.basePath ?: return AssetAnalysis(
            emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            listOf("No project base path"),
        )

        val pubspecFile = com.intellij.openapi.vfs.LocalFileSystem.getInstance()
            .findFileByPath("$basePath/pubspec.yaml")
        val declaredAssets = if (pubspecFile != null) {
            parsePubspecAssets(pubspecFile)
        } else {
            emptyList()
        }

        val declaredFonts = if (pubspecFile != null) {
            parsePubspecFonts(pubspecFile)
        } else {
            emptyList()
        }

        val psiManager = PsiManager.getInstance(project)
        val psiFile = psiManager.findFile(file)
        val referencedAssets = mutableListOf<String>()
        val referencedFonts = mutableListOf<String>()

        if (psiFile is DartFile) {
            val methods = PsiTreeUtil.collectElementsOfType(psiFile, DartMethodDeclaration::class.java)
            for (method in methods) {
                val text = method.text

                val imageMatches = Regex("""Image\.asset\(['\"]([\w/\.-]+)['\"]""").findAll(text)
                for (match in imageMatches) {
                    referencedAssets.add(match.groupValues[1])
                }

                val fontMatches = Regex("""fontFamily\s*:\s*['\"]([\w\s-]+)['\"]""").findAll(text)
                for (match in fontMatches) {
                    referencedFonts.add(match.groupValues[1])
                }

                val assetMatches = Regex("""AssetImage\(['\"]([\w/\.-]+)['\"]""").findAll(text)
                for (match in assetMatches) {
                    referencedAssets.add(match.groupValues[1])
                }
            }
        }

        val missingAssets = referencedAssets.filter { asset ->
            declaredAssets.none { asset.startsWith(it.removeSuffix("/")) }
        }

        val allFontFamilies = declaredFonts.map { it.family }
        val missingFonts = referencedFonts.filter { font ->
            font !in allFontFamilies
        }

        val warnings = mutableListOf<String>()
        if (missingAssets.isNotEmpty()) {
            warnings.add("Missing assets: ${missingAssets.joinToString(", ")}")
        }
        if (missingFonts.isNotEmpty()) {
            warnings.add("Missing fonts: ${missingFonts.joinToString(", ")}")
        }

        return AssetAnalysis(
            declaredAssets = declaredAssets,
            declaredFonts = declaredFonts,
            referencedAssets = referencedAssets,
            missingAssets = missingAssets,
            missingFonts = missingFonts,
            warnings = warnings,
        )
    }

    private fun parsePubspecAssets(pubspecFile: VirtualFile): List<String> {
        try {
            val content = String(pubspecFile.contentsToByteArray())
            val assets = mutableListOf<String>()

            val assetsSection = Regex("""flutter:\s*\n(?:[ \t]*\w.*\n)*[ \t]*assets:\s*\n((?:\s+- .*\n?)*)""")
                .find(content)
            if (assetsSection != null) {
                val lines = assetsSection.groupValues[1].split("\n")
                for (line in lines) {
                    val trimmed = line.trim()
                    if (trimmed.startsWith("- ")) {
                        assets.add(trimmed.removePrefix("- ").trim().removeSurrounding("'").removeSurrounding("\""))
                    }
                }
            }

            return assets
        } catch (e: Exception) {
            Logging.warn("Failed to parse pubspec assets: ${e.message}")
            return emptyList()
        }
    }

    private fun parsePubspecFonts(pubspecFile: VirtualFile): List<FontDeclaration> {
        try {
            val content = String(pubspecFile.contentsToByteArray())
            val fonts = mutableListOf<FontDeclaration>()

            val fontsSection = Regex(
                """flutter:\s*\n(?:[ \t]*\w.*\n)*[ \t]*fonts:\s*\n((?:\s+- family:.*\n(?:\s+fonts:\s*\n(?:\s+- asset:.*\n)*)*)*)"""
            ).find(content)

            if (fontsSection != null) {
                val fontBlocks = fontsSection.groupValues[1].split("- family:")
                for (block in fontBlocks.drop(1)) {
                    val lines = block.split("\n")
                    val family = lines[0].trim().removeSurrounding("'").removeSurrounding("\"")
                    val files = mutableListOf<String>()

                    for (line in lines) {
                        val trimmed = line.trim()
                        if (trimmed.startsWith("- asset:")) {
                            files.add(trimmed.removePrefix("- asset:").trim()
                                .removeSurrounding("'").removeSurrounding("\""))
                        }
                    }

                    if (family.isNotBlank()) {
                        fonts.add(FontDeclaration(family, files))
                    }
                }
            }

            return fonts
        } catch (e: Exception) {
            Logging.warn("Failed to parse pubspec fonts: ${e.message}")
            return emptyList()
        }
    }
}
