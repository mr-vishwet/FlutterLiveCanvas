package com.fluttercanvas.ui

import com.intellij.openapi.Disposable
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.ui.JBSplitter
import com.intellij.ui.components.JBPanel
import com.intellij.ui.jcef.JBCefBrowser
import com.intellij.util.Alarm
import com.fluttercanvas.core.Logging
import com.fluttercanvas.plugin.FlutterCanvasProjectService
import com.fluttercanvas.preview.PreviewPlan
import com.fluttercanvas.preview.RuntimeStatus
import java.awt.BorderLayout
import java.awt.Component
import javax.swing.JComponent
import javax.swing.JPanel

class EditorSplitPreview(
    private val project: Project,
    private val editor: Editor,
) : Disposable {

    private var splitter: JBSplitter? = null
    private var browser: JBCefBrowser? = null
    private var previewPanel: JBPanel<*>? = null
    private var originalParent: Component? = null
    private var isActive = false
    private val statusAlarm = Alarm(Alarm.ThreadToUse.SWING_THREAD, this)

    fun activate(plan: PreviewPlan) {
        if (isActive) {
            Logging.info("Split preview already active")
            return
        }

        val service = FlutterCanvasProjectService.getInstance(project)
        Logging.info("Activating editor split preview for: ${plan.widgetCandidate.name}")

        // Start the preview
        service.runtimeManager.startPreview(plan)

        // Create the JCEF browser
        browser = JBCefBrowser("about:blank")

        // Create the preview panel
        previewPanel = JBPanel<JBPanel<*>>(BorderLayout()).apply {
            add(browser?.component, BorderLayout.CENTER)
        }

        // Create the splitter
        splitter = JBSplitter(false, 0.5f).apply {
            proportion = 0.5f
            firstComponent = editor.contentComponent.parent as? JComponent ?: return
            secondComponent = previewPanel
        }

        // Replace the editor's parent with the splitter
        originalParent = editor.contentComponent.parent
        val editorContainer = originalParent?.parent
        if (editorContainer is JPanel) {
            editorContainer.remove(originalParent as Component)
            editorContainer.add(splitter, BorderLayout.CENTER)
            editorContainer.revalidate()
            editorContainer.repaint()
        }

        isActive = true

        // Poll for runtime status and load preview when ready
        checkRuntimeStatus()
    }

    private fun checkRuntimeStatus() {
        val service = FlutterCanvasProjectService.getInstance(project)
        val status = service.runtimeManager.status

        when (status) {
            RuntimeStatus.Running -> {
                val url = service.runtimeManager.getRuntimeUrl()
                Logging.info("Runtime ready, loading preview: $url")
                browser?.loadURL(url)
            }
            RuntimeStatus.Error -> {
                Logging.error("Runtime failed to start")
                deactivate()
            }
            RuntimeStatus.Stopped -> {
                Logging.warn("Runtime stopped unexpectedly")
            }
            else -> {
                // Still starting/compiling, check again
                statusAlarm.addRequest({ checkRuntimeStatus() }, 500)
            }
        }
    }

    fun deactivate() {
        if (!isActive) return

        Logging.info("Deactivating editor split preview")

        // Remove the splitter and restore original layout
        val editorContainer = originalParent?.parent
        if (editorContainer is JPanel && splitter != null) {
            editorContainer.remove(splitter)
            if (originalParent != null) {
                editorContainer.add(originalParent, BorderLayout.CENTER)
            }
            editorContainer.revalidate()
            editorContainer.repaint()
        }

        // Dispose browser
        browser?.dispose()
        browser = null
        splitter = null
        previewPanel = null
        originalParent = null
        isActive = false
    }

    fun isActive(): Boolean = isActive

    override fun dispose() {
        deactivate()
        statusAlarm.cancelAllRequests()
    }
}
