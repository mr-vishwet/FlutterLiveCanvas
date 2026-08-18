package com.fluttercanvas.ui

import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.fluttercanvas.plugin.FlutterCanvasProjectService
import com.fluttercanvas.preview.MatrixConfig
import com.fluttercanvas.preview.MatrixTile
import com.fluttercanvas.preview.TileCount
import com.intellij.openapi.project.Project
import java.awt.BorderLayout
import java.awt.GridBagLayout
import java.awt.GridBagConstraints
import java.awt.Insets
import java.awt.Dimension
import javax.swing.*

class MatrixPreviewPanel(private val project: Project) : JBPanel<JBPanel<*>>(BorderLayout()) {

    private val service = FlutterCanvasProjectService.getInstance(project)
    private val tileCountCombo = JComboBox<TileCount>()
    private val gridPanel = JBPanel<JBPanel<*>>(GridBagLayout())
    private val scrollPane = JBScrollPane(gridPanel)

    var currentConfig: MatrixConfig = service.matrixConfig
        private set

    private var tileEditors: MutableList<TileEditorPanel> = mutableListOf()

    init {
        buildUI()
    }

    private fun buildUI() {
        val controlsPanel = JBPanel<JBPanel<*>>(BorderLayout())
        val headerLabel = JLabel("Matrix Preview Grid")
        headerLabel.border = BorderFactory.createEmptyBorder(4, 4, 4, 4)
        controlsPanel.add(headerLabel, BorderLayout.WEST)

        val modePanel = JBPanel<JBPanel<*>>()
        modePanel.add(JLabel("Mode:"))
        for (mode in TileCount.entries) {
            tileCountCombo.addItem(mode)
        }
        tileCountCombo.selectedItem = currentConfig.tileCount
        modePanel.add(tileCountCombo)

        val applyButton = JButton("Apply")
        applyButton.addActionListener { rebuildFromUI() }
        modePanel.add(applyButton)

        controlsPanel.add(modePanel, BorderLayout.EAST)
        add(controlsPanel, BorderLayout.NORTH)
        add(scrollPane, BorderLayout.CENTER)

        tileCountCombo.addActionListener {
            val mode = tileCountCombo.selectedItem as TileCount
            rebuildGrid(mode)
        }

        rebuildGrid(currentConfig.tileCount)
    }

    fun update(config: MatrixConfig) {
        currentConfig = config
        tileCountCombo.selectedItem = config.tileCount
        rebuildGrid(config.tileCount)
    }

    private fun rebuildGrid(mode: TileCount) {
        gridPanel.removeAll()
        tileEditors.clear()

        val totalTiles = mode.totalTiles()
        val tiles = if (currentConfig.tiles.size >= totalTiles) {
            currentConfig.tiles.take(totalTiles)
        } else {
            currentConfig.tiles + List(totalTiles - currentConfig.tiles.size) { i ->
                MatrixTile(label = "Tile ${currentConfig.tiles.size + i + 1}")
            }
        }

        for (i in 0 until totalTiles) {
            val tile = tiles.getOrElse(i) { MatrixTile(label = "Tile ${i + 1}") }
            val editor = TileEditorPanel(tile, i)
            tileEditors.add(editor)

            val gbc = GridBagConstraints()
            gbc.gridx = i % mode.columns
            gbc.gridy = i / mode.columns
            gbc.fill = GridBagConstraints.BOTH
            gbc.weightx = 1.0
            gbc.weighty = 1.0
            gbc.insets = Insets(2, 2, 2, 2)
            gridPanel.add(editor, gbc)
        }

        gridPanel.revalidate()
        gridPanel.repaint()
    }

    private fun rebuildFromUI() {
        val mode = tileCountCombo.selectedItem as TileCount
        val tiles = tileEditors.map { it.toTile() }
        val config = MatrixConfig(
            enabled = mode != TileCount.Single,
            tileCount = mode,
            tiles = tiles,
        )
        currentConfig = config
        service.matrixConfig = config
        service.previewBridge.sendMatrixUpdate(config)
    }

    inner class TileEditorPanel(tile: MatrixTile, index: Int) : JBPanel<JBPanel<*>>() {
        private val deviceCombo = JComboBox(CanvasToolbar.DEVICE_PRESETS.keys.toTypedArray())
        private val orientationCombo = JComboBox(arrayOf("portrait", "landscape"))
        private val themeCombo = JComboBox(arrayOf("light", "dark", "system"))
        private val localeCombo = JComboBox(arrayOf("en", "hi", "mr", "ar", "fr", "de", "ja", "zh"))
        private val stateCombo = JComboBox(arrayOf("default", "loading", "empty", "success", "error"))
        private val labelField = JTextField(tile.label.ifEmpty { "Tile ${index + 1}" }, 12)
        private val textScaleSpinner = JSpinner(SpinnerNumberModel(tile.textScale, 0.5, 3.0, 0.25))

        init {
            border = BorderFactory.createTitledBorder(labelField.text)
            layout = BoxLayout(this, BoxLayout.Y_AXIS)

            val displayName = CanvasToolbar.DEVICE_PRESETS.entries.firstOrNull { it.key == tile.devicePreset }?.key
                ?: CanvasToolbar.DEVICE_PRESETS_SNAKE.entries.firstOrNull { it.key == tile.devicePreset }?.key
                ?: "Pixel 8"
            deviceCombo.selectedItem = displayName
            orientationCombo.selectedItem = tile.orientation
            themeCombo.selectedItem = tile.themeMode
            localeCombo.selectedItem = tile.locale
            stateCombo.selectedItem = tile.statePreset

            addRow("Device:", deviceCombo)
            addRow("Orientation:", orientationCombo)
            addRow("Theme:", themeCombo)
            addRow("Locale:", localeCombo)
            addRow("State:", stateCombo)
            addRow("Scale:", textScaleSpinner)
        }

        private fun addRow(label: String, component: JComponent) {
            val row = JBPanel<JBPanel<*>>()
            row.layout = BoxLayout(row, BoxLayout.X_AXIS)
            val labelComp = JLabel(label)
            labelComp.preferredSize = Dimension(80, 24)
            row.add(labelComp)
            row.add(component)
            add(row)
        }

        fun toTile(): MatrixTile {
            val displayName = deviceCombo.selectedItem as String
            val snakeKey = CanvasToolbar.DEVICE_PRESETS_SNAKE.keys
                .zip(CanvasToolbar.DEVICE_PRESETS.keys)
                .firstOrNull { it.second == displayName }?.first
                ?: displayName
            return MatrixTile(
                devicePreset = snakeKey,
                orientation = orientationCombo.selectedItem as String,
                themeMode = themeCombo.selectedItem as String,
                locale = localeCombo.selectedItem as String,
                textScale = (textScaleSpinner.value as Number).toDouble(),
                statePreset = stateCombo.selectedItem as String,
                label = labelField.text,
            )
        }
    }
}
