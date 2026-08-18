package com.fluttercanvas.ui

import com.intellij.openapi.project.Project
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.panel
import com.fluttercanvas.plugin.FlutterCanvasProjectService
import com.fluttercanvas.preview.*
import java.awt.*
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.*
import javax.swing.border.EmptyBorder
import javax.swing.border.TitledBorder

/**
 * Page 2 – The exhaustive settings panel.
 *
 * Sections:
 *  1. Device & Display
 *  2. Appearance
 *  3. Widget State
 *  4. Data Mocking
 *  5. Grid / Matrix
 *  6. Accessibility
 *  7. History
 *  8. Advanced
 *  9. About
 */
class SettingsPage(
    private val project: Project,
    private val onApplyAndPreview: () -> Unit,
) : JBPanel<JBPanel<*>>(BorderLayout()) {

    private val service = FlutterCanvasProjectService.getInstance(project)

    // ── Device & Display ───────────────────────────────────────────────────
    private val deviceCombo      = JComboBox<String>()
    private val customWidthField = JTextField("0", 5)
    private val customHeightField = JTextField("0", 5)
    private val orientationCombo = JComboBox(arrayOf("Portrait", "Landscape"))
    private val densitySlider    = JSlider(1, 4, 3).apply { majorTickSpacing = 1; paintTicks = true; paintLabels = true }

    // ── Appearance ─────────────────────────────────────────────────────────
    private val themeCombo       = JComboBox(arrayOf("Light", "Dark", "System"))
    private val localeCombo      = JComboBox(arrayOf("en", "hi", "mr", "ar", "fr", "de", "ja", "zh", "es", "pt"))
    private val customLocaleField = JTextField("", 6)
    private val textScaleSlider  = JSlider(50, 200, 100).apply {
        majorTickSpacing = 50; paintTicks = true; paintLabels = true
        setLabelTable(createStandardLabels(50))
    }

    // ── Widget State ────────────────────────────────────────────────────────
    private val stateCombo       = JComboBox(arrayOf("Default", "Loading", "Empty", "Success", "Error"))
    private val scrollOffsetField = JTextField("0", 5)

    // ── Data Mocking ────────────────────────────────────────────────────────
    private val mimicCheckbox    = JCheckBox("Enable data mocking", true)
    private val itemCountSpinner = JSpinner(SpinnerNumberModel(10, 1, 200, 1))
    private val seedField        = JTextField("42", 5)

    // ── Grid / Matrix ───────────────────────────────────────────────────────
    private val gridModeCombo    = JComboBox<TileCount>()

    // ── Accessibility ───────────────────────────────────────────────────────
    private val reduceMotionBox  = JCheckBox("Reduce motion")
    private val highContrastBox  = JCheckBox("High contrast")
    private val largeTextBox     = JCheckBox("Large text mode")
    private val boldTextBox      = JCheckBox("Bold text")

    // ── Advanced ────────────────────────────────────────────────────────────
    private val wsPortField      = JTextField("${service.runtimeManager.getRuntimePort() + 1}", 7)
    private val flutterSdkField  = JTextField("auto-detect", 20)
    private val buildFlagsField  = JTextField("", 20)

    // ── History ─────────────────────────────────────────────────────────────
    private val historyList      = JList<String>()

    init {
        background = JBColor(Color(0x1E1E1E), Color(0x1E1E1E))
        buildLayout()
        populateFromService()
    }

    // ── Layout ─────────────────────────────────────────────────────────────

    private fun buildLayout() {
        val content = JBPanel<JBPanel<*>>().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            isOpaque = false
            border = EmptyBorder(12, 14, 12, 14)

            add(sectionLabel("◉  Device & Display"))
            add(deviceAndDisplaySection())
            add(vertGap(10))

            add(sectionLabel("◐  Appearance"))
            add(appearanceSection())
            add(vertGap(10))

            add(sectionLabel("◷  Widget State"))
            add(widgetStateSection())
            add(vertGap(10))

            add(sectionLabel("◈  Data Mocking"))
            add(dataMockingSection())
            add(vertGap(10))

            add(sectionLabel("⊞  Grid / Matrix"))
            add(gridSection())
            add(vertGap(10))

            add(sectionLabel("♿  Accessibility"))
            add(accessibilitySection())
            add(vertGap(10))

            add(sectionLabel("⏱  History"))
            add(historySection())
            add(vertGap(10))

            add(sectionLabel("⚙  Advanced"))
            add(advancedSection())
            add(vertGap(10))

            add(sectionLabel("ℹ  About"))
            add(aboutSection())
            add(vertGap(16))
        }

        val scroll = JBScrollPane(content).apply {
            border = null
            verticalScrollBarPolicy = JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
            horizontalScrollBarPolicy = JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        }

        val applyBtn = JButton("  ▶  Apply & Go to Preview  ").apply {
            font = Font(font.name, Font.BOLD, 13)
            background = JBColor(Color(0x4CAF50), Color(0x3DAA47))
            foreground = Color.WHITE
            border = EmptyBorder(10, 24, 10, 24)
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            isFocusPainted = false
            isContentAreaFilled = true
            addActionListener { applyAndPreview() }
        }

        val footer = JPanel(FlowLayout(FlowLayout.CENTER))
        footer.isOpaque = false
        footer.border = EmptyBorder(8, 0, 12, 0)
        footer.add(applyBtn)

        add(scroll,  BorderLayout.CENTER)
        add(footer,  BorderLayout.SOUTH)
    }

    // ── Sections ────────────────────────────────────────────────────────────

    private fun deviceAndDisplaySection(): JComponent = cardPanel {
        add(row2("Device:", deviceCombo.also { cb ->
            CanvasToolbar.DEVICE_PRESETS.keys.forEach { cb.addItem(it) }
            cb.selectedItem = "Pixel 8"
            styleCombo(cb)
        }))
        add(row2("Orientation:", styleCombo(orientationCombo)))
        add(rowN("Custom size (0 = preset):",
            JLabel("W:"), customWidthField, JLabel("  H:"), customHeightField, JLabel("px")))
        add(row2("Pixel density:", densitySlider))
    }

    private fun appearanceSection(): JComponent = cardPanel {
        add(row2("Theme:", styleCombo(themeCombo)))
        add(row2("Locale:", styleCombo(localeCombo)))
        add(row2("Custom locale:", customLocaleField.also { styleTextField(it) }))
        add(row2("Text scale (%):", textScaleSlider))
    }

    private fun widgetStateSection(): JComponent = cardPanel {
        add(row2("State:", styleCombo(stateCombo)))
        add(row2("Initial scroll offset:", scrollOffsetField.also { styleTextField(it) }))
    }

    private fun dataMockingSection(): JComponent = cardPanel {
        add(row2("", mimicCheckbox.also { styleCheck(it) }))
        add(row2("Item count:", itemCountSpinner))
        add(row2("Random seed:", seedField.also { styleTextField(it) }))
    }

    private fun gridSection(): JComponent = cardPanel {
        add(row2("Tile layout:", gridModeCombo.also { cb ->
            TileCount.entries.forEach { cb.addItem(it) }
            styleCombo(cb)
        }))
    }

    private fun accessibilitySection(): JComponent = cardPanel {
        add(row2("", reduceMotionBox.also { styleCheck(it) }))
        add(row2("", highContrastBox.also { styleCheck(it) }))
        add(row2("", largeTextBox.also { styleCheck(it) }))
        add(row2("", boldTextBox.also { styleCheck(it) }))
    }

    private fun historySection(): JComponent {
        val panel = cardPanel()
        historyList.apply {
            background = JBColor(Color(0x2B2B2B), Color(0x2B2B2B))
            foreground = JBColor(Color(0xCCCCCC), Color(0xCCCCCC))
            selectionBackground = JBColor(Color(0x3A3F4B), Color(0x3A3F4B))
            font = Font(Font.MONOSPACED, Font.PLAIN, 12)
            visibleRowCount = 5
            addMouseListener(object : MouseAdapter() {
                override fun mouseClicked(e: MouseEvent) {
                    if (e.clickCount == 2) rePreviewSelected()
                }
            })
        }
        refreshHistory()
        val scrolled = JBScrollPane(historyList).apply { border = null }
        val rePreviewBtn = JButton("Re-preview selected").apply {
            addActionListener { rePreviewSelected() }
        }
        val row = JPanel(BorderLayout(8, 0))
        row.isOpaque = false
        row.add(scrolled, BorderLayout.CENTER)
        row.add(rePreviewBtn, BorderLayout.EAST)
        panel.add(row)
        return panel
    }

    private fun advancedSection(): JComponent = cardPanel {
        add(row2("WebSocket port:", wsPortField.also { styleTextField(it) }))
        add(row2("Flutter SDK path:", flutterSdkField.also { styleTextField(it) }))
        add(row2("Extra build flags:", buildFlagsField.also { styleTextField(it) }))
    }

    private fun aboutSection(): JComponent = cardPanel {
        val version = try {
            javaClass.getResourceAsStream("/META-INF/plugin.xml")
                ?.bufferedReader()?.use { it.readText() }
                ?.let { Regex("<version>(.*?)</version>").find(it)?.groupValues?.get(1) }
                ?: "dev"
        } catch (e: Exception) {
            "dev"
        }
        add(JLabel("<html><span style='color:#888;font-size:11px'>Flutter Canvas  v$version<br>" +
                "Live widget preview plugin for Android Studio.<br>" +
                "<a href='https://github.com/'>Changelog</a></span></html>"))
    }

    // ── Apply ────────────────────────────────────────────────────────────────

    private fun applyAndPreview() {
        val deviceKey = CanvasToolbar.DEVICE_PRESETS_SNAKE.keys.toList()
            .getOrElse(deviceCombo.selectedIndex) { "pixel_8" }
        val devicePreset = CanvasToolbar.DEVICE_PRESETS[deviceCombo.selectedItem as? String]
        val w = customWidthField.text.toIntOrNull()?.takeIf { it > 0 } ?: devicePreset?.first ?: 412
        val h = customHeightField.text.toIntOrNull()?.takeIf { it > 0 } ?: devicePreset?.second ?: 915

        val locale = customLocaleField.text.trim().takeIf { it.isNotEmpty() }
            ?: localeCombo.selectedItem as String

        service.dataMimicConfig = service.dataMimicConfig.copy(
            enabled   = mimicCheckbox.isSelected,
            itemCount = itemCountSpinner.value as Int,
        )

        val tileMode = gridModeCombo.selectedItem as TileCount
        service.matrixConfig = service.matrixConfig.copy(
            tileCount = tileMode,
            enabled   = tileMode != TileCount.Single,
        )

        service.accessibilityConfig = service.accessibilityConfig.copy(
            reduceMotion  = reduceMotionBox.isSelected,
            highContrast  = highContrastBox.isSelected,
        )

        val variant = VariantPayload(
            device      = deviceKey,
            orientation = if (orientationCombo.selectedItem == "Landscape") "landscape" else "portrait",
            themeMode   = when (themeCombo.selectedItem) {
                "Dark"   -> "dark"
                "System" -> "system"
                else     -> "light"
            },
            locale      = locale,
            textScale   = textScaleSlider.value / 100.0,
            state       = when (stateCombo.selectedItem) {
                "Loading" -> "loading"; "Empty" -> "empty"
                "Success" -> "success"; "Error" -> "error"
                else      -> "default"
            },
        )
        service.previewBridge.sendApplyVariant(variant)
        onApplyAndPreview()
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private fun populateFromService() {
        mimicCheckbox.isSelected = service.dataMimicConfig.enabled
        itemCountSpinner.value   = service.dataMimicConfig.itemCount
        gridModeCombo.selectedItem = service.matrixConfig.tileCount
        refreshHistory()
    }

    fun refreshHistory() {
        val entries = service.historyManager.getEntries()
        val model = DefaultListModel<String>()
        entries.forEach { model.addElement(it.widgetName) }
        historyList.model = model
    }

    private fun rePreviewSelected() {
        val selected = historyList.selectedValue ?: return
        val plan = service.currentPreviewPlan ?: return
        if (plan.widgetCandidate.name == selected) {
            service.runtimeManager.startPreview(plan)
            onApplyAndPreview()
        }
    }

    // ── UI style helpers ─────────────────────────────────────────────────────

    private fun cardPanel(build: JPanel.() -> Unit = {}): JPanel {
        val p = JPanel().apply {
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            background = JBColor(Color(0x2B2B2B), Color(0x2B2B2B))
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(JBColor(Color(0x3A3A3A), Color(0x3A3A3A)), 1, true),
                EmptyBorder(10, 12, 10, 12)
            )
            alignmentX = Component.LEFT_ALIGNMENT
            maximumSize = Dimension(Int.MAX_VALUE, Int.MAX_VALUE)
        }
        p.build()
        return p
    }

    private fun sectionLabel(text: String): JLabel {
        return JLabel(text).apply {
            font = Font(font.name, Font.BOLD, 11)
            foreground = JBColor(Color(0x82AAFF), Color(0x82AAFF))
            border = EmptyBorder(6, 2, 4, 0)
            alignmentX = Component.LEFT_ALIGNMENT
        }
    }

    private fun row2(label: String, control: JComponent): JPanel {
        val row = JPanel(BorderLayout(8, 0)).apply {
            isOpaque = false
            maximumSize = Dimension(Int.MAX_VALUE, 32)
            border = EmptyBorder(3, 0, 3, 0)
        }
        if (label.isNotEmpty()) {
            val lbl = JLabel(label).apply {
                preferredSize = Dimension(160, 24)
                foreground = JBColor(Color(0xA0A0A0), Color(0xA0A0A0))
                font = Font(font.name, Font.PLAIN, 11)
            }
            row.add(lbl, BorderLayout.WEST)
        }
        row.add(control, BorderLayout.CENTER)
        return row
    }

    private fun rowN(label: String, vararg controls: JComponent): JPanel {
        val row = JPanel(FlowLayout(FlowLayout.LEFT, 4, 0)).apply {
            isOpaque = false
            maximumSize = Dimension(Int.MAX_VALUE, 32)
        }
        if (label.isNotEmpty()) row.add(JLabel(label).apply {
            foreground = JBColor(Color(0xA0A0A0), Color(0xA0A0A0))
            font = Font(font.name, Font.PLAIN, 11)
        })
        controls.forEach { row.add(it) }
        return row
    }

    private fun vertGap(h: Int) = Box.createVerticalStrut(h)

    private fun <T> styleCombo(cb: JComboBox<T>): JComboBox<T> {
        cb.background = JBColor(Color(0x3C3F41), Color(0x3C3F41))
        cb.foreground = JBColor(Color(0xCCCCCC), Color(0xCCCCCC))
        cb.font = Font(cb.font.name, Font.PLAIN, 11)
        return cb
    }

    private fun styleTextField(tf: JTextField): JTextField {
        tf.background = JBColor(Color(0x3C3F41), Color(0x3C3F41))
        tf.foreground = JBColor(Color(0xCCCCCC), Color(0xCCCCCC))
        tf.caretColor = Color.WHITE
        tf.font = Font(Font.MONOSPACED, Font.PLAIN, 11)
        tf.border = BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(JBColor(Color(0x555555), Color(0x555555))),
            EmptyBorder(2, 6, 2, 6)
        )
        return tf
    }

    private fun styleCheck(cb: JCheckBox): JCheckBox {
        cb.isOpaque = false
        cb.foreground = JBColor(Color(0xCCCCCC), Color(0xCCCCCC))
        cb.font = Font(cb.font.name, Font.PLAIN, 11)
        return cb
    }
}
