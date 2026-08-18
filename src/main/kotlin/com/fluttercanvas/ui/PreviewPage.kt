package com.fluttercanvas.ui

import com.intellij.openapi.project.Project
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.ui.jcef.JBCefBrowser
import com.fluttercanvas.core.Logging
import com.fluttercanvas.plugin.FlutterCanvasProjectService
import com.fluttercanvas.preview.VariantPayload
import java.awt.*
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.*
import javax.swing.border.EmptyBorder

/**
 * Page 1 – The full-window live preview.
 *
 * Layout:
 * ┌──────────────────────────────────────────────────────────┐
 * │ [Device chip] [▶] [⟳] [⏹]  ·  Widget name   [⚙]        │  ← actionStrip
 * ├──────────────────────────────────────────────────────────┤
 * │                                                          │
 * │                   JCEF Browser                           │
 * │                 (or fallback HTML)                       │
 * │                                                          │
 * │ ● Status badge ─────────────────────────────────────────│  ← status overlay
 * └──────────────────────────────────────────────────────────┘
 */
class PreviewPage(
    private val project: Project,
    private val onOpenSettings: () -> Unit,
) : JBPanel<JBPanel<*>>(BorderLayout()) {

    // ── browser ────────────────────────────────────────────────────────────
    var browser: JBCefBrowser? = null
        private set

    // ── action strip controls ──────────────────────────────────────────────
    private val deviceLabel = JLabel("Pixel 8")
    private val widgetLabel = JBLabel("No widget selected")
    private val statusDot   = JLabel("●")
    private val statusText  = JBLabel("Ready")

    // ── service ────────────────────────────────────────────────────────────
    private val service = FlutterCanvasProjectService.getInstance(project)

    // ── viewport fields (must be declared before init so they are non-null when buildBrowserPanel() runs) ──
    private val imageLabel = JLabel()
    private val centerContainer = JPanel(GridBagLayout())
    private var viewportCardLayout: CardLayout? = null
    private var viewportHostPanel: JPanel? = null

    init {
        background = JBColor(Color(0x1E1E1E), Color(0x1E1E1E))
        buildLayout()
    }

    // ── layout ─────────────────────────────────────────────────────────────

    private fun buildLayout() {
        add(buildActionStrip(), BorderLayout.NORTH)
        add(buildBrowserPanel(), BorderLayout.CENTER)
        add(buildStatusBar(),   BorderLayout.SOUTH)
    }

    /** Slim single-row control strip across the top of the preview pane. */
    private fun buildActionStrip(): JPanel {
        val strip = JPanel(BorderLayout())
        strip.background = JBColor(Color(0x2B2B2B), Color(0x2B2B2B))
        strip.border = EmptyBorder(6, 10, 6, 10)
        strip.preferredSize = Dimension(-1, 40)

        // Left: device chip + action buttons
        val left = JPanel(FlowLayout(FlowLayout.LEFT, 6, 0))
        left.isOpaque = false

        deviceLabel.apply {
            font = Font(font.name, Font.PLAIN, 11)
            foreground = JBColor(Color(0xA0A0A0), Color(0xA0A0A0))
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(JBColor(Color(0x444444), Color(0x444444)), 1, true),
                EmptyBorder(2, 8, 2, 8)
            )
        }
        left.add(deviceLabel)
        left.add(Box.createHorizontalStrut(4))
        left.add(iconButton("▶", "Start Preview", JBColor(Color(0x4CAF50), Color(0x4CAF50))) {
            onStatus("Starting…")
            PreviewActionHelper.startPreview(project) { msg -> onStatus(msg) }
        })
        left.add(iconButton("⟳", "Hot Reload") { service.runtimeManager.hotReload() })
        left.add(iconButton("⏹", "Hot Restart") { service.runtimeManager.hotRestart() })

        // Center: widget name
        val center = JPanel(FlowLayout(FlowLayout.CENTER, 0, 0))
        center.isOpaque = false
        widgetLabel.apply {
            font = Font(font.name, Font.BOLD, 12)
            foreground = JBColor(Color(0xDDDDDD), Color(0xDDDDDD))
        }
        center.add(widgetLabel)

        // Right: multi-screen + settings gear
        val right = JPanel(FlowLayout(FlowLayout.RIGHT, 6, 0))
        right.isOpaque = false
        right.add(iconButton("⊞", "Multi-Screen Preview") {
            onStatus("Starting multi-screen…")
            PreviewActionHelper.startMultiScreen(project) { msg -> onStatus(msg) }
        })
        right.add(iconButton("⚙", "Open Settings", JBColor(Color(0x82AAFF), Color(0x82AAFF))) {
            onOpenSettings()
        })

        strip.add(left,   BorderLayout.WEST)
        strip.add(center, BorderLayout.CENTER)
        strip.add(right,  BorderLayout.EAST)
        return strip
    }


    /** High-performance native Swing viewport with optional JBCef fallback. */
    private fun buildBrowserPanel(): JComponent {
        centerContainer.background = Color(0x1E1E1E)
        imageLabel.horizontalAlignment = SwingConstants.CENTER
        imageLabel.verticalAlignment = SwingConstants.CENTER
        centerContainer.add(imageLabel)

        val scrollPane = javax.swing.JScrollPane(centerContainer)
        scrollPane.border = null
        scrollPane.viewport.background = Color(0x1E1E1E)

        val host = JPanel(CardLayout())
        viewportCardLayout = host.layout as CardLayout
        viewportHostPanel = host

        host.add(scrollPane, "image")
        loadEmptyState()

        try {
            browser = JBCefBrowser()
            host.add(browser!!.component, "browser")
        } catch (e: Exception) {
            Logging.warn("JBCef unavailable: ${e.message}")
        }

        return host
    }

    private fun buildFallbackPanel(): JPanel {
        val panel = JPanel(GridBagLayout())
        panel.background = Color(0x1E1E1E)
        val lbl = JLabel("<html><center><span style='color:#666;font-size:14px'>Preview Engine Ready<br><small>Open a Dart file and press ▶ Start</small></span></center></html>")
        panel.add(lbl)
        return panel
    }

    /** Thin status bar below the browser. */
    private fun buildStatusBar(): JPanel {
        val bar = JPanel(FlowLayout(FlowLayout.LEFT, 8, 4))
        bar.background = JBColor(Color(0x252525), Color(0x252525))
        statusDot.foreground = JBColor(Color(0x4CAF50), Color(0x4CAF50))
        statusDot.font = Font(statusDot.font.name, Font.PLAIN, 10)
        statusText.foreground = JBColor(Color(0x888888), Color(0x888888))
        statusText.font = Font(statusText.font.name, Font.PLAIN, 11)
        bar.add(statusDot)
        bar.add(statusText)
        return bar
    }

    // ── public API ─────────────────────────────────────────────────────────

    fun loadUrl(url: String) {
        val basePath = project.basePath
        val pngFile = if (basePath != null) java.io.File(basePath, ".dart_tool/plugin/.flutter_canvas/preview_frame.png") else null

        var attempts = 0
        val timer = Timer(200, null)
        timer.addActionListener {
            attempts++
            if (pngFile != null && pngFile.exists() && pngFile.length() > 0) {
                timer.stop()
                loadPreviewImage(pngFile)
            } else if (attempts >= 1500) { // 5 minute (300s) poll limit
                timer.stop()
                if (url.startsWith("http") && browser != null && viewportHostPanel != null) {
                    viewportCardLayout?.show(viewportHostPanel, "browser")
                    browser?.loadURL(url)
                } else {
                    onStatus("No frame captured — check ☰ Logs tab")
                }
            }
        }
        timer.start()
        statusDot.foreground = JBColor(Color(0x4CAF50), Color(0x4CAF50))
    }

    fun loadPreviewImage(file: java.io.File) {
        SwingUtilities.invokeLater {
            try {
                if (file.exists() && file.length() > 0) {
                    val bytes = file.readBytes()
                    val rawIcon = ImageIcon(bytes)
                    val img = rawIcon.image
                    val maxH = 650
                    val width = img.getWidth(null)
                    val height = img.getHeight(null)

                    if (height > 0) {
                        val scale = maxH.toDouble() / height.toDouble()
                        val targetW = (width * scale).toInt().coerceAtLeast(1)
                        val targetH = (height * scale).toInt().coerceAtLeast(1)
                        val scaled = img.getScaledInstance(targetW, targetH, Image.SCALE_SMOOTH)
                        imageLabel.icon = ImageIcon(scaled)
                    } else {
                        imageLabel.icon = rawIcon
                    }
                    imageLabel.text = null

                    if (viewportHostPanel != null && viewportCardLayout != null) {
                        viewportCardLayout?.show(viewportHostPanel, "image")
                    }

                    val base64 = java.util.Base64.getEncoder().encodeToString(bytes)
                    val htmlView = """
                        <!DOCTYPE html>
                        <html>
                        <body style='display:flex;align-items:center;justify-content:center;
                                     min-height:100vh;margin:0;background:#1e1e1e;'>
                            <div style='padding:20px;box-shadow:0 10px 30px rgba(0,0,0,0.5);border-radius:12px;background:#111;'>
                                <img src='data:image/png;base64,$base64' style='max-height:80vh;border-radius:8px;' />
                            </div>
                        </body>
                        </html>
                    """.trimIndent()
                    browser?.loadHTML(htmlView)
                    statusDot.foreground = JBColor(Color(0x4CAF50), Color(0x4CAF50))
                    onStatus("Preview: Ready")
                }
            } catch (e: Exception) {
                Logging.warn("Failed to display rendered image: ${e.message}")
            }
        }
    }

    fun loadEmptyState() {
        if (viewportHostPanel != null && viewportCardLayout != null) {
            viewportCardLayout?.show(viewportHostPanel, "image")
        }
        imageLabel.icon = null
        imageLabel.text = "<html><center><div style='font-size:36px;color:#555;'>◉</div><br><span style='color:#aaa;font-size:14px;font-weight:bold;'>No preview active</span><br><span style='color:#666;font-size:12px;'>Open a Flutter widget file and press ▶ Start</span></center></html>"
        browser?.loadHTML(stateHtml("No preview active", "Open a Flutter widget file and press ▶ Start"))
    }

    fun loadLoadingState() {
        if (viewportHostPanel != null && viewportCardLayout != null) {
            viewportCardLayout?.show(viewportHostPanel, "image")
        }
        imageLabel.icon = null
        imageLabel.text = "<html><center><div style='font-size:36px;color:#4CAF50;'>⟳</div><br><span style='color:#aaa;font-size:14px;font-weight:bold;'>Rendering preview...</span><br><span style='color:#666;font-size:12px;'>Running native Flutter engine</span></center></html>"
        browser?.loadHTML(stateHtml("Starting preview…", "Warming the Flutter runtime"))
    }

    fun updateWidgetName(name: String) {
        widgetLabel.text = name
    }

    fun updateDeviceLabel(name: String) {
        deviceLabel.text = name
    }

    fun onStatus(msg: String) {
        SwingUtilities.invokeLater {
            statusText.text = msg
            val isError = msg.contains("Error", ignoreCase = true) || msg.contains("failed", ignoreCase = true)
            statusDot.foreground = when {
                isError -> JBColor(Color(0xF44336), Color(0xF44336))
                msg.contains("Preview:") -> JBColor(Color(0x4CAF50), Color(0x4CAF50))
                else -> JBColor(Color(0xFFA500), Color(0xFFA500))
            }
        }
    }

    // ── helpers ────────────────────────────────────────────────────────────

    private fun iconButton(
        icon: String,
        tooltip: String,
        normalColor: Color = JBColor(Color(0xCCCCCC), Color(0xCCCCCC)),
        onClick: () -> Unit,
    ): JLabel {
        return JLabel(icon).apply {
            this.toolTipText = tooltip
            foreground = normalColor
            font = Font(font.name, Font.PLAIN, 14)
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            border = EmptyBorder(2, 6, 2, 6)
            addMouseListener(object : MouseAdapter() {
                override fun mouseClicked(e: MouseEvent) = onClick()
                override fun mouseEntered(e: MouseEvent) { foreground = Color.WHITE }
                override fun mouseExited(e: MouseEvent)  { foreground = normalColor }
            })
        }
    }

    private fun stateHtml(title: String, subtitle: String) = """
        <!DOCTYPE html>
        <html>
        <body style='display:flex;align-items:center;justify-content:center;
                     height:100vh;margin:0;font-family:-apple-system,BlinkMacSystemFont,sans-serif;
                     background:#1e1e1e;color:#ccc;'>
            <div style='text-align:center;'>
                <div style='font-size:40px;margin-bottom:16px;opacity:0.3'>◉</div>
                <h2 style='color:#fff;margin:0 0 8px;font-weight:500;font-size:18px;'>$title</h2>
                <p style='color:#666;font-size:13px;margin:0;'>$subtitle</p>
            </div>
        </body>
        </html>
    """.trimIndent()
}
