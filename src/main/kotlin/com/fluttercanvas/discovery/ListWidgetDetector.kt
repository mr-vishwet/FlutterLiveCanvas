package com.fluttercanvas.discovery

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiManager
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.DartFile
import com.jetbrains.lang.dart.psi.DartClassDefinition
import com.jetbrains.lang.dart.psi.DartMethodDeclaration
import com.fluttercanvas.core.Logging
import com.fluttercanvas.preview.ListWidgetInfo
import com.fluttercanvas.preview.ListWidgetType

class ListWidgetDetector {

    private val listViewPattern = Regex("""ListView\s*\.\s*builder\s*\(""")
    private val listViewDirectPattern = Regex("""ListView\s*\(""")
    private val gridViewBuilderPattern = Regex("""GridView\s*\.\s*builder\s*\(""")
    private val gridViewCountPattern = Regex("""GridView\s*\.\s*count\s*\(""")
    private val gridViewDirectPattern = Regex("""GridView\s*\(""")

    fun detect(project: Project, file: VirtualFile, candidate: WidgetCandidate): List<ListWidgetInfo> {
        val psiManager = PsiManager.getInstance(project)
        val psiFile = psiManager.findFile(file)

        if (psiFile !is DartFile) return emptyList()

        val buildMethod = extractBuildMethodText(psiFile, candidate.name) ?: return emptyList()

        val results = mutableListOf<ListWidgetInfo>()

        val listViewBuilderMatches = listViewPattern.findAll(buildMethod)
        for (match in listViewBuilderMatches) {
            val itemWidget = extractItemWidget(buildMethod, match.range.last)
            results.add(
                ListWidgetInfo(
                    type = ListWidgetType.ListView,
                    variableName = inferVariableName(buildMethod, match.range.first),
                    itemWidgetName = itemWidget,
                    itemCount = 10,
                )
            )
        }

        val gridViewBuilderMatches = gridViewBuilderPattern.findAll(buildMethod)
        for (match in gridViewBuilderMatches) {
            val itemWidget = extractItemWidget(buildMethod, match.range.last)
            results.add(
                ListWidgetInfo(
                    type = ListWidgetType.GridView,
                    variableName = inferVariableName(buildMethod, match.range.first),
                    itemWidgetName = itemWidget,
                    itemCount = 10,
                    crossAxisCount = 2,
                )
            )
        }

        val gridViewCountMatches = gridViewCountPattern.findAll(buildMethod)
        for (match in gridViewCountMatches) {
            val count = extractCrossAxisCount(buildMethod, match.range.last)
            val itemWidget = extractItemWidget(buildMethod, match.range.last)
            results.add(
                ListWidgetInfo(
                    type = ListWidgetType.GridView,
                    variableName = inferVariableName(buildMethod, match.range.first),
                    itemWidgetName = itemWidget,
                    itemCount = 10,
                    crossAxisCount = count ?: 2,
                )
            )
        }

        return results
    }

    private fun extractItemWidget(source: String, fromIndex: Int): String? {
        val itemBuilderIdx = source.indexOf("itemBuilder", fromIndex)
        if (itemBuilderIdx < 0) return null

        val openParenIdx = source.indexOf('(', itemBuilderIdx)
        if (openParenIdx < 0) return null

        val arrowIdx = source.indexOf("=>", openParenIdx)
        val openBraceIdx = source.indexOf('{', openParenIdx)

        val codeStart = when {
            arrowIdx > 0 && (openBraceIdx < 0 || arrowIdx < openBraceIdx) -> arrowIdx + 2
            openBraceIdx > 0 -> openBraceIdx + 1
            else -> return null
        }

        val widgetStart = Regex("""\w+""").find(source, codeStart)?.range?.first ?: -1
        if (widgetStart < 0) return null

        val widgetMatch = Regex("""([A-Z]\w*)""").find(source, widgetStart) ?: return null
        val candidateName = widgetMatch.value

        if (candidateName in knownFlutterWidgets) return null

        return candidateName
    }

    private fun extractCrossAxisCount(source: String, fromIndex: Int): Int? {
        val crossAxisIdx = source.indexOf("crossAxisCount", fromIndex)
        if (crossAxisIdx < 0) return null

        val colonIdx = source.indexOf(':', crossAxisIdx)
        if (colonIdx < 0) return null

        val numberMatch = Regex("""\d+""").find(source, colonIdx)
        return numberMatch?.value?.toIntOrNull()
    }

    private fun inferVariableName(source: String, index: Int): String? {
        val before = source.substring(maxOf(0, index - 50), index)
        val assignMatch = Regex("""(\w+)\s*=""").findAll(before).lastOrNull()
        return assignMatch?.groupValues?.get(1)
    }

    private fun extractBuildMethodText(psiFile: DartFile, className: String): String? {
        val classDefs = PsiTreeUtil.collectElementsOfType(psiFile, DartClassDefinition::class.java)
        val targetClass = classDefs.firstOrNull { it.name == className } ?: return null

        val methods = PsiTreeUtil.collectElementsOfType(targetClass, DartMethodDeclaration::class.java)
        return methods.firstOrNull { it.name == "build" }?.text
    }

    companion object {
        private val knownFlutterWidgets = setOf(
            "Container", "Row", "Column", "Stack", "Text", "Icon", "Image",
            "SizedBox", "Padding", "Center", "Align", "Expanded", "Flexible",
            "Card", "ListTile", "CircleAvatar", "Chip", "Badge",
            "Material", "InkWell", "GestureDetector", "ElevatedButton",
            "TextButton", "OutlinedButton", "FilledButton", "IconButton",
            "TextField", "TextFormField", "DropdownButtonFormField",
            "AppBar", "BottomNavigationBar", "NavigationBar",
        )
    }
}
