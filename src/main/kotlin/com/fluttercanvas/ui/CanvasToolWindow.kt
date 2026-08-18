package com.fluttercanvas.ui

import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.SimpleToolWindowPanel
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBPanel
import com.intellij.ui.content.ContentFactory
import com.fluttercanvas.core.Logging
import com.fluttercanvas.diagnostics.DiagnosticEvent
import com.fluttercanvas.plugin.FlutterCanvasProjectService
import com.fluttercanvas.preview.*
import java.awt.*
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.*
import javax.swing.border.EmptyBorder

// ─────────────────────────────────────────────────────────────────────────────
// Factory
// ─────────────────────────────────────────────────────────────────────────────

class CanvasToolWindowFactory : ToolWindowFactory, DumbAware {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel  = CanvasToolWindowPanel(project)
        val content = ContentFactory.getInstance().createContent(panel, null, false)
        toolWindow.contentManager.addContent(content)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Main Panel  (two-page: Preview ↔ Settings)
// ─────────────────────────────────────────────────────────────────────────────

class CanvasToolWindowPanel(private val project: Project) : SimpleToolWindowPanel(true, true) {

    private val service = FlutterCanvasProjectService.getInstance(project)

    // ── Pages ────────────────────────────────────────────────────────────────
    private val cardLayout   = CardLayout()
    private val cardHost     = JBPanel<JBPanel<*>>(cardLayout)

    val previewPage  = PreviewPage(project, onOpenSettings  = { showSettings() })
    val settingsPage = SettingsPage(project, onApplyAndPreview = { showPreview() })
    val logsPage     = LogsPage(project)

    // ── Sub-panels retained for external callers ─────────────────────────────
    val inspectorPanel      = InspectorPanel()
    val propertyPanel       = PropertyPanel()
    val errorOverlay        = ErrorOverlayPanel()
    val consolePanel        = ConsolePanel()
    val diagnosticsPanel    = DiagnosticsPanel()
    val accessibilityControls = AccessibilityControls()
    val matrixPreviewPanel  = MatrixPreviewPanel(project)

    // ── Nav tab buttons ──────────────────────────────────────────────────────
    private val previewTabBtn  = navButton("◉  Preview",  selected = true)
    private val settingsTabBtn = navButton("⚙  Settings", selected = false)
    private val logsTabBtn     = navButton("☰  Logs",     selected = false)

    companion object {
        private const val PAGE_PREVIEW  = "preview"
        private const val PAGE_SETTINGS = "settings"
        private const val PAGE_LOGS     = "logs"
    }

    init {
        buildUI()
    }

    // ── Build ────────────────────────────────────────────────────────────────

    private fun buildUI() {
        // nav bar
        val navBar = buildNavBar()

        // card host
        cardHost.add(previewPage,  PAGE_PREVIEW)
        cardHost.add(settingsPage, PAGE_SETTINGS)
        cardHost.add(logsPage,     PAGE_LOGS)
        cardLayout.show(cardHost, PAGE_PREVIEW)

        // root
        val root = JBPanel<JBPanel<*>>(BorderLayout())
        root.add(navBar,   BorderLayout.NORTH)
        root.add(cardHost, BorderLayout.CENTER)

        setContent(root)
    }

    private fun buildNavBar(): JPanel {
        val bar = JPanel(BorderLayout())
        bar.background = JBColor(Color(0x252525), Color(0x252525))
        bar.border      = BorderFactory.createMatteBorder(0, 0, 1, 0,
            JBColor(Color(0x3A3A3A), Color(0x3A3A3A)))
        bar.preferredSize = Dimension(-1, 38)

        val tabs = JPanel(FlowLayout(FlowLayout.LEFT, 0, 0))
        tabs.isOpaque = false

        previewTabBtn.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) = showPreview()
        })
        settingsTabBtn.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) = showSettings()
        })
        logsTabBtn.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) = showLogs()
        })

        tabs.add(previewTabBtn)
        tabs.add(settingsTabBtn)
        tabs.add(logsTabBtn)
        bar.add(tabs, BorderLayout.WEST)
        return bar
    }

    // ── Navigation ───────────────────────────────────────────────────────────

    fun showPreview() {
        cardLayout.show(cardHost, PAGE_PREVIEW)
        setTabSelected(previewTabBtn,  selected = true)
        setTabSelected(settingsTabBtn, selected = false)
        setTabSelected(logsTabBtn,     selected = false)
        settingsPage.refreshHistory()
    }

    fun showSettings() {
        cardLayout.show(cardHost, PAGE_SETTINGS)
        setTabSelected(settingsTabBtn, selected = true)
        setTabSelected(previewTabBtn,  selected = false)
        setTabSelected(logsTabBtn,     selected = false)
        settingsPage.refreshHistory()
    }

    fun showLogs() {
        cardLayout.show(cardHost, PAGE_LOGS)
        setTabSelected(logsTabBtn,     selected = true)
        setTabSelected(previewTabBtn,  selected = false)
        setTabSelected(settingsTabBtn, selected = false)
    }

    // ── Public API (called by actions / service) ──────────────────────────────

    /** Load a live URL into the JCEF browser and switch to the Preview page. */
    fun loadPreviewUrl(url: String) {
        showPreview()
        previewPage.loadUrl(url)
    }

    fun showEmptyState()   { previewPage.loadEmptyState() }
    fun showLoadingState() { previewPage.loadLoadingState() }

    /** Poll until the rendered PNG appears on disk, then display it. */
    fun loadPreviewWhenReady(widgetName: String) {
        showPreview()
        previewPage.loadLoadingState()
        previewPage.updateWidgetName(widgetName)

        val basePath = project.basePath ?: return
        val pngFile = java.io.File(basePath, ".dart_tool/plugin/.flutter_canvas/preview_frame.png")
        // Delete any stale frame from a previous run so we don't show old image
        if (pngFile.exists()) pngFile.delete()

        val timer = Timer(300, null)
        var attempts = 0
        timer.addActionListener {
            attempts++
            when {
                pngFile.exists() && pngFile.length() > 0 -> {
                    timer.stop()
                    previewPage.loadPreviewImage(pngFile)
                    updateStatus("Preview: $widgetName")
                }
                service.runtimeManager.status == RuntimeStatus.Error -> {
                    timer.stop()
                    previewPage.onStatus("Flutter failed — check ☰ Logs tab")
                }
                attempts >= 1000 -> { // 5 min (300s) timeout
                    timer.stop()
                    previewPage.onStatus("Timeout — Flutter did not render within 5m")
                }
                attempts % 10 == 0 -> {
                    previewPage.onStatus("Rendering… (${attempts * 300 / 1000}s)")
                }
            }
        }
        timer.initialDelay = 300
        timer.start()
    }


    fun updateStatus(text: String) {
        previewPage.onStatus(text)
    }

    fun updateAll(metadata: WidgetMetadata, diagnostics: List<DiagnosticEvent>) {
        val session = service.sessionManager.getCurrentSession()
        inspectorPanel.update(metadata, session)
        propertyPanel.update(metadata, service.dataMimicConfig)
        diagnosticsPanel.update(diagnostics)
        if (diagnostics.isNotEmpty()) errorOverlay.showDiagnostic(diagnostics.last())
    }

    fun showSetupCard(
        constructorPlan: ConstructorPlan,
        dependencyPlan: DependencyPlan? = null,
        onApprove: (Map<String, String>) -> Unit,
    ) {
        // Show a setup dialog modal — not embedded in the preview canvas any more
        val dialog = SetupCardDialog(constructorPlan, dependencyPlan, onApprove)
        dialog.show()
    }

    fun showDiagnostic(diagnostic: DiagnosticEvent) {
        errorOverlay.showDiagnostic(diagnostic)
        diagnosticsPanel.update(listOf(diagnostic))
    }

    fun logConsole(category: String, message: String, severity: String = "info") {
        consolePanel.addMessage(category, message, severity)
    }

    fun updateMatrixConfig(config: MatrixConfig) {
        matrixPreviewPanel.update(config)
        service.previewBridge.sendMatrixUpdate(config)
    }

    fun updateAccessibilityConfig(config: AccessibilityConfig) {
        accessibilityControls.setConfig(config)
        service.previewBridge.sendAccessibilityUpdate(config)
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun navButton(text: String, selected: Boolean): JLabel {
        val lbl = JLabel(text)
        lbl.font   = Font(lbl.font.name, Font.PLAIN, 12)
        lbl.border = EmptyBorder(10, 18, 10, 18)
        lbl.cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        setTabSelected(lbl, selected)
        return lbl
    }

    private fun setTabSelected(lbl: JLabel, selected: Boolean) {
        if (selected) {
            lbl.foreground = JBColor(Color(0x82AAFF), Color(0x82AAFF))
            lbl.border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0,
                    JBColor(Color(0x82AAFF), Color(0x82AAFF))),
                EmptyBorder(10, 18, 8, 18)
            )
        } else {
            lbl.foreground = JBColor(Color(0x888888), Color(0x888888))
            lbl.border = EmptyBorder(10, 18, 10, 18)
        }
    }
}
