package com.fluttercanvas.ui

import com.intellij.execution.services.ServiceViewManager
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.LogicalPosition
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.fluttercanvas.core.Logging
import com.fluttercanvas.discovery.ConstructorAnalyzer
import com.fluttercanvas.discovery.DependencyResolver
import com.fluttercanvas.discovery.ListWidgetDetector
import com.fluttercanvas.discovery.WidgetCandidate
import com.fluttercanvas.discovery.WidgetDiscoveryService
import com.fluttercanvas.plugin.FlutterCanvasProjectService
import com.fluttercanvas.preview.InstantiationStatus
import com.fluttercanvas.preview.PreviewPlan
import com.fluttercanvas.preview.WidgetMetadata
import java.util.concurrent.ConcurrentHashMap

class PreviewCurrentWidgetGutterAction : AnAction() {

    companion object {
        private val activePreviews = ConcurrentHashMap<String, EditorSplitPreview>()
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return
        val caretOffset = editor.caretModel.offset

        val previewKey = "${file.path}:${caretOffset}"

        // If preview is already active for this location, deactivate it
        val existingPreview = activePreviews[previewKey]
        if (existingPreview != null && existingPreview.isActive()) {
            Logging.info("Toggling off preview for: ${file.name}")
            existingPreview.deactivate()
            activePreviews.remove(previewKey)
            return
        }

        // Discover widget at cursor
        val service = FlutterCanvasProjectService.getInstance(project)
        val discoveryService = WidgetDiscoveryService()
        val result = discoveryService.discoverWidgets(project, file, caretOffset)

        val primary = result.primary
        if (primary == null) {
            Logging.warn("No previewable widget found at cursor in ${file.name}")
            return
        }

        // Analyze the widget
        val constructorAnalyzer = ConstructorAnalyzer()
        val constructorPlan = constructorAnalyzer.analyze(project, file, primary)

        val dependencyResolver = DependencyResolver()
        val dependencyPlan = dependencyResolver.resolve(project, file, primary)

        val listWidgetDetector = ListWidgetDetector()
        val listWidgets = listWidgetDetector.detect(project, file, primary)

        val plan = PreviewPlan(
            id = "${file.path}::${primary.name}",
            widgetCandidate = primary,
            description = "Preview ${primary.name}",
            constructorPlan = constructorPlan,
            dependencyPlan = dependencyPlan,
            listWidgets = listWidgets,
            dataMimicConfig = service.dataMimicConfig,
            matrixConfig = service.matrixConfig,
            accessibilityConfig = service.accessibilityConfig,
        )

        service.setPreviewPlan(plan)
        service.startPreviewSession(plan)

        val metadata = WidgetMetadata(
            name = primary.name,
            kind = primary.widgetKind,
            listViews = listWidgets.filter { it.type.name == "ListView" },
            gridViews = listWidgets.filter { it.type.name == "GridView" },
            constructorParams = constructorPlan.parameters,
            dependencies = dependencyPlan.wrappers,
            totalChildren = listWidgets.size,
        )
        service.setWidgetMetadata(metadata)

        // Activate the split preview
        val splitPreview = EditorSplitPreview(project, editor)
        activePreviews[previewKey] = splitPreview
        splitPreview.activate(plan)

        Logging.info("Split preview activated for: ${primary.name}")
    }

    override fun update(e: AnActionEvent) {
        val project = e.project
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE)
        val editor = e.getData(CommonDataKeys.EDITOR)

        e.presentation.isEnabledAndVisible = project != null &&
            file != null &&
            file.name.endsWith(".dart") &&
            editor != null
    }

    override fun getActionUpdateThread(): ActionUpdateThread {
        return ActionUpdateThread.BGT
    }
}
