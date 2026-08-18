package com.fluttercanvas.preview

import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.DartFile
import com.jetbrains.lang.dart.psi.DartClassDefinition
import com.fluttercanvas.core.Logging

enum class ChangeKind {
    Irrelevant,
    UiOnly,
    Structural,
    Unknown,
}

data class ChangeClassification(
    val kind: ChangeKind,
    val affectedWidget: String? = null,
    val requiresRegeneration: Boolean = false,
    val requiresRestart: Boolean = false,
    val confidence: Double = 1.0,
)

class ChangeClassifier {

    private val structuralPatterns = listOf(
        "class ", "extends ", "implements ", "with ",
        "import ", "part of ", "part '",
        "Widget build", "createState", "State<",
        "@override", "factory ", "const ",
    )

    fun classify(psiFile: PsiFile, oldContent: String, newContent: String): ChangeClassification {
        if (psiFile !is DartFile) {
            return ChangeClassification(ChangeKind.Irrelevant, confidence = 1.0)
        }

        val diff = computeDiff(oldContent, newContent)

        if (diff.removedLines.isEmpty() && diff.addedLines.isEmpty()) {
            return ChangeClassification(ChangeKind.Irrelevant, confidence = 1.0)
        }

        val affectedClass = findAffectedClass(psiFile)
        if (affectedClass == null) {
            return ChangeClassification(ChangeKind.Structural, requiresRestart = true, confidence = 0.6)
        }

        val allChangedLines = diff.addedLines + diff.removedLines
        val isStructural = allChangedLines.any { line ->
            structuralPatterns.any { pattern -> line.trimStart().startsWith(pattern) }
        }

        return if (isStructural) {
            ChangeClassification(
                kind = ChangeKind.Structural,
                affectedWidget = affectedClass,
                requiresRegeneration = true,
                requiresRestart = true,
                confidence = 0.9,
            )
        } else {
            ChangeClassification(
                kind = ChangeKind.UiOnly,
                affectedWidget = affectedClass,
                requiresRegeneration = false,
                requiresRestart = false,
                confidence = 0.85,
            )
        }
    }

    fun classifyByStrings(oldContent: String, newContent: String): ChangeClassification {
        val diff = computeDiff(oldContent, newContent)

        if (diff.removedLines.isEmpty() && diff.addedLines.isEmpty()) {
            return ChangeClassification(ChangeKind.Irrelevant, confidence = 1.0)
        }

        val allChangedLines = diff.addedLines + diff.removedLines
        val isStructural = allChangedLines.any { line ->
            structuralPatterns.any { pattern -> line.trimStart().startsWith(pattern) }
        }

        return if (isStructural) {
            ChangeClassification(ChangeKind.Structural, requiresRegeneration = true, requiresRestart = true, confidence = 0.8)
        } else {
            ChangeClassification(ChangeKind.UiOnly, confidence = 0.8)
        }
    }

    private fun findAffectedClass(psiFile: DartFile): String? {
        val classes = PsiTreeUtil.collectElementsOfType(psiFile, DartClassDefinition::class.java)
        return classes.firstOrNull { it.name != null }?.name
    }

    private fun computeDiff(oldContent: String, newContent: String): DiffResult {
        val oldLines = oldContent.lines()
        val newLines = newContent.lines()
        val added = mutableListOf<String>()
        val removed = mutableListOf<String>()

        val oldSet = oldLines.toSet()
        val newSet = newLines.toSet()

        for (line in newLines) {
            if (line !in oldSet) added.add(line)
        }
        for (line in oldLines) {
            if (line !in newSet) removed.add(line)
        }

        return DiffResult(addedLines = added, removedLines = removed)
    }

    private data class DiffResult(
        val addedLines: List<String>,
        val removedLines: List<String>,
    )
}
