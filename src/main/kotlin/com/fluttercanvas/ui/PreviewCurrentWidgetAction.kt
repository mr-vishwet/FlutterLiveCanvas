package com.fluttercanvas.ui

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.wm.ToolWindowManager
import com.fluttercanvas.core.Logging
import com.fluttercanvas.diagnostics.DiagnosticCode
import com.fluttercanvas.discovery.WidgetDiscoveryService
import com.fluttercanvas.discovery.ConstructorAnalyzer
import com.fluttercanvas.discovery.DependencyResolver
import com.fluttercanvas.discovery.ListWidgetDetector
import com.fluttercanvas.discovery.ThemeAnalyzer
import com.fluttercanvas.plugin.FlutterCanvasProjectService
import com.fluttercanvas.preview.PreviewHarnessGenerator
import com.fluttercanvas.preview.PreviewPlan
import com.fluttercanvas.preview.PreviewBridge
import com.fluttercanvas.preview.InstantiationStatus
import com.fluttercanvas.preview.WidgetMetadata
import com.fluttercanvas.preview.VariantPayload

class PreviewCurrentWidgetAction : AnAction() {

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return
        val editor = e.getData(CommonDataKeys.EDITOR)
        val caretOffset = editor?.caretModel?.offset ?: 0

        val service = FlutterCanvasProjectService.getInstance(project)
        val discoveryService = WidgetDiscoveryService()
        val result = discoveryService.discoverWidgets(project, file, caretOffset)

        val primary = result.primary
        if (primary == null) {
            service.diagnosticsEngine.report(
                code = DiagnosticCode.NoPreviewableWidget,
                sourceLocation = file.path,
            )
            Logging.warn("No previewable widgets found in ${file.name}")
            return
        }

        val constructorAnalyzer = ConstructorAnalyzer()
        val constructorPlan = constructorAnalyzer.analyze(project, file, primary)

        val dependencyResolver = DependencyResolver()
        val dependencyPlan = dependencyResolver.resolve(project, file, primary)

        val listWidgetDetector = ListWidgetDetector()
        val listWidgets = listWidgetDetector.detect(project, file, primary)

        val themeAnalyzer = ThemeAnalyzer()
        val themeInfo = themeAnalyzer.analyze(project, file, primary)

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
            themeInfo = themeInfo,
        )
        service.setPreviewPlan(plan)
        service.startPreviewSession(plan)

        // Phase 6.3: start the WebSocket bridge so the runtime can receive
        // selectWidget/variant/hotReload commands over the wire.
        service.previewBridge.connectWithPolicy(PreviewBridge.DEFAULT_PORT, service.getSecurityPolicy())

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

        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Flutter Canvas")
        if (toolWindow != null) {
            toolWindow.show()
            val content = toolWindow.contentManager.getContent(0)
            val panel = content?.component as? CanvasToolWindowPanel

            if (panel != null) {
                panel.updateAll(metadata, service.diagnosticsEngine.getDiagnostics())
                panel.logConsole("lifecycle", "Preview started: ${primary.name}")
                panel.logConsole("discovery", "Status: ${constructorPlan.status}, Dependencies: ${dependencyPlan.wrappers.size}")
            }

            val needsSetup = constructorPlan.status == InstantiationStatus.GuidedInstantiable ||
                constructorPlan.status == InstantiationStatus.RecursiveInstantiable ||
                constructorPlan.status == InstantiationStatus.Blocked

            if (needsSetup) {
                panel?.showSetupCard(
                    constructorPlan = constructorPlan,
                    dependencyPlan = dependencyPlan,
                    onApprove = { values ->
                        val updatedPlan = plan.copy(
                            constructorPlan = constructorPlan.copy(
                                parameters = constructorPlan.parameters.map { param ->
                                    val userValue = values[param.name]
                                    if (userValue != null) param.copy(suggestedValue = userValue)
                                    else param
                                }
                            )
                        )
                        service.setPreviewPlan(updatedPlan)

                        val runtimeReady = service.runtimeManager.startPreview(updatedPlan)
                        if (runtimeReady) {
                            panel?.loadPreviewWhenReady(primary.name)
                            panel?.logConsole("lifecycle", "Generating preview...")
                            service.previewBridge.sendSelectWidget(
                                primary.name,
                                VariantPayload(device = service.lastDevicePreset),
                            )
                        } else {
                            panel?.showLoadingState()
                        }
                    }
                )
                return
            }

            val runtimeReady = service.runtimeManager.startPreview(plan)
            if (runtimeReady) {
                panel?.loadPreviewWhenReady(primary.name)
                panel?.logConsole("lifecycle", "Generating preview for: ${primary.name}")
                service.previewBridge.sendSelectWidget(
                    primary.name,
                    VariantPayload(device = service.lastDevicePreset),
                )
            } else {
                panel?.showLoadingState()
                panel?.logConsole("lifecycle", "Runtime starting...", "warn")
            }
        }

        Logging.info("Preview started for: ${primary.name} — status: ${constructorPlan.status}, deps: ${dependencyPlan.wrappers.size}")
    }

    override fun update(e: AnActionEvent) {
        val project = e.project
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE)
        e.presentation.isEnabledAndVisible = project != null && file != null && file.name.endsWith(".dart")
    }

    override fun getActionUpdateThread(): ActionUpdateThread {
        return ActionUpdateThread.BGT
    }
}
