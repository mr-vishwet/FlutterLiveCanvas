package com.fluttercanvas.plugin

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.wm.ToolWindowManager
import com.fluttercanvas.core.Logging
import com.fluttercanvas.discovery.ConstructorAnalyzer
import com.fluttercanvas.discovery.DependencyResolver
import com.fluttercanvas.discovery.ListWidgetDetector
import com.fluttercanvas.discovery.WidgetDiscoveryService
import com.fluttercanvas.preview.InstantiationStatus
import com.fluttercanvas.preview.PreviewPlan
import com.fluttercanvas.preview.RuntimeStatus
import com.fluttercanvas.preview.WidgetMetadata
import com.fluttercanvas.ui.CanvasToolWindowPanel
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Provides the Preview/SwiftUI-style default: selecting a Dart file is enough
 * to start a preview.  The Flutter process remains an implementation detail;
 * users never need to launch their full application or an emulator.
 */
class AutoPreviewController(private val project: Project) {
    private val starting = AtomicBoolean(false)

    fun preview(file: VirtualFile) {
        if (!file.name.endsWith(".dart") || !starting.compareAndSet(false, true)) return

        ApplicationManager.getApplication().executeOnPooledThread {
            try {
                val service = FlutterCanvasProjectService.getInstance(project)
                val current = service.currentPreviewPlan
                if (current?.widgetCandidate?.filePath == file.path &&
                    service.runtimeManager.status in setOf(RuntimeStatus.Compiling, RuntimeStatus.Running)
                ) return@executeOnPooledThread

                val result = com.intellij.openapi.application.ReadAction.compute<Pair<PreviewPlan, WidgetMetadata>?, Exception> {
                    val discovery = WidgetDiscoveryService().discoverWidgets(project, file, caretOffset = 0)
                    val candidate = discovery.primary ?: return@compute null
                    val constructorPlan = ConstructorAnalyzer().analyze(project, file, candidate)

                    if (constructorPlan.status == InstantiationStatus.Blocked) return@compute null

                    val dependencies = DependencyResolver().resolve(project, file, candidate)
                    val lists = ListWidgetDetector().detect(project, file, candidate)
                    val p = PreviewPlan(
                        id = "${file.path}::${candidate.name}",
                        widgetCandidate = candidate,
                        description = "Preview ${candidate.name}",
                        constructorPlan = constructorPlan,
                        dependencyPlan = dependencies,
                        listWidgets = lists,
                        dataMimicConfig = service.dataMimicConfig,
                        matrixConfig = service.matrixConfig,
                        accessibilityConfig = service.accessibilityConfig,
                    )
                    val m = WidgetMetadata(
                        name = candidate.name,
                        kind = candidate.widgetKind,
                        listViews = lists.filter { it.type.name == "ListView" },
                        gridViews = lists.filter { it.type.name == "GridView" },
                        constructorParams = constructorPlan.parameters,
                        dependencies = dependencies.wrappers,
                        totalChildren = lists.size,
                    )
                    p to m
                } ?: return@executeOnPooledThread

                val plan = result.first
                val metadata = result.second

                service.setPreviewPlan(plan)
                service.startPreviewSession(plan)
                service.setWidgetMetadata(metadata)

                if (!service.runtimeManager.startPreview(plan)) return@executeOnPooledThread

                ApplicationManager.getApplication().invokeLater {
                    val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Flutter Canvas") ?: return@invokeLater
                    toolWindow.show()
                    val panel = toolWindow.contentManager.getContent(0)?.component as? CanvasToolWindowPanel
                    panel?.updateAll(service.currentMetadata ?: return@invokeLater, service.diagnosticsEngine.getDiagnostics())
                    panel?.loadPreviewWhenReady(metadata.name)
                }
            } catch (e: Exception) {
                Logging.error("Automatic preview failed for ${file.path}: ${e.message}", e)
            } finally {
                starting.set(false)
            }
        }
    }
}
