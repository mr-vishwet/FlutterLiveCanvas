package com.fluttercanvas.ui

import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.fluttercanvas.preview.WidgetMetadata
import com.fluttercanvas.preview.ListWidgetInfo
import com.fluttercanvas.preview.ListWidgetType
import java.awt.BorderLayout
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Insets
import javax.swing.JLabel
import javax.swing.JSeparator
import javax.swing.SwingConstants
import javax.swing.border.EmptyBorder

class MetadataPanel : JBPanel<JBPanel<*>>(BorderLayout()) {

    private val contentPanel = JBPanel<JBPanel<*>>(GridBagLayout())
    private val gbc = GridBagConstraints().apply {
        fill = GridBagConstraints.HORIZONTAL
        anchor = GridBagConstraints.WEST
        insets = Insets(2, 8, 2, 8)
        weightx = 1.0
        gridx = 0
    }

    init {
        border = EmptyBorder(4, 0, 4, 0)
        val scrollPane = JBScrollPane(contentPanel)
        scrollPane.border = null
        add(scrollPane, BorderLayout.CENTER)
        showEmptyState()
    }

    fun update(metadata: WidgetMetadata) {
        contentPanel.removeAll()
        var row = 0

        addSectionHeader("Widget", row++)

        addLabel("Name:", metadata.name, row++)
        addLabel("Type:", metadata.kind.name, row++)
        addSeparator(row++)

        if (metadata.listViews.isNotEmpty() || metadata.gridViews.isNotEmpty()) {
            addSectionHeader("Lists", row++)
            for (lv in metadata.listViews) {
                addLabel("  ListView:", "${lv.itemCount} items", row++)
            }
            for (gv in metadata.gridViews) {
                addLabel("  GridView:", "${gv.itemCount} items (${gv.crossAxisCount ?: 2} cols)", row++)
            }
            addSeparator(row++)
        }

        if (metadata.constructorParams.isNotEmpty()) {
            addSectionHeader("Constructor", row++)
            for (param in metadata.constructorParams) {
                val status = if (param.isRequired) "\u2713 required" else "(optional)"
                if (param.isRequired) {
                    addLabel("  ${param.name}:", "${param.type}  $status", row++)
                }
            }
            addSeparator(row++)
        }

        if (metadata.dependencies.isNotEmpty()) {
            addSectionHeader("Dependencies", row++)
            for (dep in metadata.dependencies) {
                addLabel("  ${dep.framework.name}:", dep.typeName, row++)
            }
            addSeparator(row++)
        }

        if (metadata.totalChildren > 0) {
            addLabel("Children:", "${metadata.totalChildren}", row++)
        }

        contentPanel.revalidate()
        contentPanel.repaint()
    }

    fun showEmptyState() {
        contentPanel.removeAll()
        var row = 0
        addLabel("No widget", "preview selected", row++)
        addLabel("Open a Flutter", "file and press", row++)
        addLabel("\u2318\u21E7P", "to preview", row++)
        contentPanel.revalidate()
        contentPanel.repaint()
    }

    fun showLoadingState() {
        contentPanel.removeAll()
        var row = 0
        addLabel("Analyzing", "widget...", row++)
        contentPanel.revalidate()
        contentPanel.repaint()
    }

    private fun addSectionHeader(text: String, gridY: Int) {
        gbc.gridy = gridY
        val label = JLabel(text).apply {
            font = font.deriveFont(java.awt.Font.BOLD)
        }
        contentPanel.add(label, gbc)
    }

    private fun addLabel(key: String, value: String, gridY: Int) {
        gbc.gridy = gridY
        val panel = JBPanel<JBPanel<*>>(BorderLayout())
        panel.add(JLabel(key).apply {
            font = font.deriveFont(font.size - 1f)
        }, BorderLayout.WEST)
        panel.add(JLabel(value).apply {
            font = font.deriveFont(font.size - 1f)
            foreground = java.awt.Color(0x99, 0x99, 0x99)
        }, BorderLayout.EAST)
        contentPanel.add(panel, gbc)
    }

    private fun addSeparator(gridY: Int) {
        gbc.gridy = gridY
        contentPanel.add(JSeparator(SwingConstants.HORIZONTAL), gbc)
    }
}
