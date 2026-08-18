package com.fluttercanvas.ui

import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindowManager
import com.fluttercanvas.core.Logging
import com.fluttercanvas.discovery.ConstructorAnalyzer
import com.fluttercanvas.discovery.DependencyResolver
import com.fluttercanvas.discovery.ListWidgetDetector
import com.fluttercanvas.discovery.WidgetDiscoveryService
import com.fluttercanvas.plugin.FlutterCanvasProjectService
import com.fluttercanvas.preview.PreviewPlan
import com.fluttercanvas.preview.RuntimeStatus
import javax.swing.SwingUtilities

/**
 * Centralised preview-start logic reused by [PreviewPage] and [SettingsPage].
 * All Swing callbacks are dispatched on the EDT via [SwingUtilities.invokeLater].
 */
object PreviewActionHelper {

    fun startPreview(
        project: Project,
        onStatus: (String) -> Unit,
    ) {
        val (file, offset) = getEditorInfo(project) ?: return onStatus("Open a Dart file first")
        launchOnWorker(project, multiScreen = false, virtualFile = file, caretOffset = offset, onStatus = onStatus)
    }

    fun startMultiScreen(
        project: Project,
        onStatus: (String) -> Unit,
    ) {
        val (file, offset) = getEditorInfo(project) ?: return onStatus("Open a Dart file first")
        launchOnWorker(project, multiScreen = true, virtualFile = file, caretOffset = offset, onStatus = onStatus)
    }

    private fun getEditorInfo(project: Project): Pair<com.intellij.openapi.vfs.VirtualFile, Int>? {
        val fem = FileEditorManager.getInstance(project)
        val editor = fem.selectedEditors.filterIsInstance<TextEditor>().firstOrNull()?.editor ?: return null
        val file   = fem.selectedFiles.firstOrNull()?.takeIf { it.name.endsWith(".dart") } ?: return null
        return file to editor.caretModel.offset
    }

    private fun launchOnWorker(
        project: Project,
        multiScreen: Boolean,
        virtualFile: com.intellij.openapi.vfs.VirtualFile,
        caretOffset: Int,
        onStatus: (String) -> Unit,
    ) {
        Thread {
            try {
                edt { onStatus("Discovering widget…") }

                val plan = com.intellij.openapi.application.ReadAction.compute<PreviewPlan?, Exception> {
                    val discoveryService = WidgetDiscoveryService()
                    val result = discoveryService.discoverWidgets(project, virtualFile, caretOffset)
                    val primary = result.primary
                        ?: run {
                            edt { onStatus("No widget found at cursor") }
                            return@compute null
                        }

                    val service = FlutterCanvasProjectService.getInstance(project)
                    val constructorPlan = ConstructorAnalyzer().analyze(project, virtualFile, primary)
                    val dependencyPlan  = DependencyResolver().resolve(project, virtualFile, primary)
                    val listWidgets     = ListWidgetDetector().detect(project, virtualFile, primary)

                    PreviewPlan(
                        id                = "${virtualFile.path}::${primary.name}",
                        widgetCandidate   = primary,
                        description       = "Preview ${primary.name}",
                        constructorPlan   = constructorPlan,
                        dependencyPlan    = dependencyPlan,
                        listWidgets       = listWidgets,
                        dataMimicConfig   = service.dataMimicConfig,
                        matrixConfig      = service.matrixConfig,
                        accessibilityConfig = service.accessibilityConfig,
                    )
                } ?: return@Thread

                val service = FlutterCanvasProjectService.getInstance(project)
                service.setPreviewPlan(plan)
                val primaryName = plan.widgetCandidate.name

                val started = if (multiScreen) {
                    edt { onStatus("Starting multi-screen for $primaryName…") }
                    service.runtimeManager.startMultiScreenPreview(plan)
                } else {
                    service.startPreviewSession(plan)
                    edt { onStatus("Starting preview for $primaryName…") }
                    service.runtimeManager.startPreview(plan)
                }

                if (started) {
                    edt { onStatus("Flutter compiling…") }
                    pollAndLoad(project, primaryName, onStatus)
                } else {
                    edt { onStatus("Failed to start Flutter runtime") }
                }
            } catch (e: Exception) {
                Logging.error("Preview launch failed: ${e.message}", e)
                edt { onStatus("Error – ${e.message}") }
            }
        }.start()
    }

    fun pollAndLoad(
        project: Project,
        widgetName: String,
        onStatus: (String) -> Unit,
    ) {
        val basePath = project.basePath ?: return
        val pngFile = java.io.File(basePath, ".dart_tool/plugin/.flutter_canvas/preview_frame.png")

        Thread {
            val service = FlutterCanvasProjectService.getInstance(project)
            var attempts = 0
            while (attempts < 600) {
                Thread.sleep(500)
                attempts++

                // The moment the PNG appears on disk, show it immediately
                // (flutter test writes it before process exits)
                if (pngFile.exists() && pngFile.length() > 0) {
                    Logging.info("Preview frame ready: ${pngFile.absolutePath}")
                    edt {
                        onStatus("Preview: $widgetName")
                        loadPngInToolWindow(project, pngFile, widgetName)
                    }
                    return@Thread
                }

                when (service.runtimeManager.status) {
                    RuntimeStatus.Error -> {
                        edt { onStatus("Flutter failed — check ☰ Logs tab") }
                        return@Thread
                    }
                    else -> {
                        if (attempts % 4 == 0) {
                            edt { onStatus("Rendering… (${attempts / 2}s)") }
                        }
                    }
                }
            }
            edt { onStatus("Timeout – Flutter did not render within 5m") }
        }.start()
    }

    private fun loadPngInToolWindow(project: Project, pngFile: java.io.File, widgetName: String) {
        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Flutter Canvas") ?: return
        val content = toolWindow.contentManager.getContent(0) ?: return
        val panel = content.component as? CanvasToolWindowPanel ?: return
        toolWindow.show()
        panel.showPreview()
        panel.previewPage.loadPreviewImage(pngFile)
        panel.updateStatus("Preview: $widgetName")
    }



    private fun edt(block: () -> Unit) = SwingUtilities.invokeLater(block)
}
