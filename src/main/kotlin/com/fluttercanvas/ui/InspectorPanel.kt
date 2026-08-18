package com.fluttercanvas.ui

import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.fluttercanvas.preview.PreviewSession
import com.fluttercanvas.preview.WidgetMetadata
import com.fluttercanvas.preview.ParameterInstantiationPlan
import java.awt.GridBagLayout
import java.awt.GridBagConstraints
import java.awt.Insets
import java.awt.Font
import javax.swing.*
import javax.swing.border.EmptyBorder

class InspectorPanel : JBPanel<JBPanel<*>>(GridBagLayout()) {

    private val gbc = GridBagConstraints()
    private var currentMetadata: WidgetMetadata? = null

    private val nameLabel = JLabel()
    private val kindLabel = JLabel()
    private val renderCountLabel = JLabel()
    private val paramPanel = JBPanel<JBPanel<*>>()
    private val depPanel = JBPanel<JBPanel<*>>()
    private val listPanel = JBPanel<JBPanel<*>>()
    private val runtimePanel = JBPanel<JBPanel<*>>()

    private val editableParams = mutableMapOf<String, JTextField>()
    private var onParamChanged: ((String, String) -> Unit)? = null

    init {
        border = EmptyBorder(8, 8, 8, 8)
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        showEmptyState()
    }

    fun setOnParamChanged(listener: (String, String) -> Unit) {
        onParamChanged = listener
    }

    fun update(metadata: WidgetMetadata, session: PreviewSession?) {
        currentMetadata = metadata
        removeAll()

        addSectionHeader("Widget Identity")
        addInfoRow("Name:", metadata.name)
        addInfoRow("Kind:", metadata.kind.name)
        addInfoRow("Render count:", session?.renderCount?.toString() ?: "0")

        if (metadata.constructorParams.isNotEmpty()) {
            addSectionHeader("Constructor Parameters")
            for (param in metadata.constructorParams) {
                val isRequired = param.isRequired && !param.hasDefault
                val label = "${param.name}: ${param.type}" +
                    (if (isRequired) "  ⚠ required" else "")
                val valueField = JTextField(param.suggestedValue ?: "", 20)
                if (param.paramHints.isNotEmpty()) {
                    valueField.toolTipText = param.paramHints.joinToString(" | ")
                }
                editableParams[param.name] = valueField

                val row = JBPanel<JBPanel<*>>()
                row.layout = BoxLayout(row, BoxLayout.X_AXIS)
                val labelComp = JLabel(label)
                labelComp.font = labelComp.font.deriveFont(11f)
                row.add(labelComp)
                row.add(Box.createHorizontalStrut(8))
                row.add(valueField)

                val finalName = param.name
                valueField.addActionListener {
                    onParamChanged?.invoke(finalName, valueField.text)
                }

                add(row)
            }
        }

        if (metadata.listViews.isNotEmpty() || metadata.gridViews.isNotEmpty()) {
            addSectionHeader("List / Grid Views")
            for (lv in metadata.listViews) {
                addInfoRow("ListView", "item: ${lv.itemWidgetName ?: "?"}, count: ${lv.itemCount}")
            }
            for (gv in metadata.gridViews) {
                addInfoRow("GridView", "cols: ${gv.crossAxisCount ?: "?"}, count: ${gv.itemCount}")
            }
        }

        if (metadata.dependencies.isNotEmpty()) {
            addSectionHeader("Dependencies")
            for (dep in metadata.dependencies) {
                addInfoRow(dep.framework.name, dep.typeName)
            }
        }

        addSectionHeader("Runtime")
        addInfoRow("Children:", metadata.totalChildren.toString())

        revalidate()
        repaint()
    }

    fun showEmptyState() {
        removeAll()
        addPlaceholder("No widget selected", "Open a Flutter widget file and press ⌘⇧P")
    }

    fun showLoadingState() {
        removeAll()
        addPlaceholder("Analyzing widget...", "Scanning for preview candidates")
    }

    private fun addSectionHeader(text: String) {
        val header = JLabel("<html><b>$text</b></html>")
        header.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, java.awt.Color(200, 200, 200, 50)),
            EmptyBorder(8, 0, 4, 0),
        )
        header.font = header.font.deriveFont(12f)
        add(header)
    }

    private fun addInfoRow(label: String, value: String) {
        val row = JBPanel<JBPanel<*>>()
        row.layout = BoxLayout(row, BoxLayout.X_AXIS)
        val labelComp = JLabel("$label ")
        labelComp.font = labelComp.font.deriveFont(11f)
        labelComp.foreground = java.awt.Color(180, 180, 180)
        val valueComp = JLabel(value)
        valueComp.font = valueComp.font.deriveFont(Font.BOLD, 11f)
        row.add(labelComp)
        row.add(valueComp)
        add(row)
    }

    private fun addPlaceholder(title: String, subtitle: String) {
        val titleLabel = JLabel(title)
        titleLabel.font = titleLabel.font.deriveFont(Font.BOLD, 14f)
        titleLabel.alignmentX = CENTER_ALIGNMENT
        add(titleLabel)

        val subLabel = JLabel(subtitle)
        subLabel.font = subLabel.font.deriveFont(11f)
        subLabel.foreground = java.awt.Color(150, 150, 150)
        subLabel.alignmentX = CENTER_ALIGNMENT
        add(subLabel)
    }
}
