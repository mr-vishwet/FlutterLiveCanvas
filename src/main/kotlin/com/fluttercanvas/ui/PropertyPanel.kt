package com.fluttercanvas.ui

import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.fluttercanvas.preview.ParameterInstantiationPlan
import com.fluttercanvas.preview.WidgetMetadata
import com.fluttercanvas.preview.DataMimicConfig
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.awt.Font
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Insets
import javax.swing.JButton
import javax.swing.JCheckBox
import javax.swing.JLabel
import javax.swing.JSeparator
import javax.swing.JSpinner
import javax.swing.JTextField
import javax.swing.SpinnerNumberModel
import javax.swing.SwingConstants
import javax.swing.border.EmptyBorder

class PropertyPanel(
    private val onParamChanged: (String, String) -> Unit = { _, _ -> },
    private val onMimicToggled: (Boolean) -> Unit = {},
    private val onCountChanged: (Int) -> Unit = {},
    private val onReset: () -> Unit = {},
) : JBPanel<JBPanel<*>>(BorderLayout()) {

    private val contentPanel = JBPanel<JBPanel<*>>(GridBagLayout())
    private val gbc = GridBagConstraints().apply {
        fill = GridBagConstraints.HORIZONTAL
        anchor = GridBagConstraints.WEST
        insets = Insets(2, 8, 2, 8)
        weightx = 1.0
        gridx = 0
    }

    private val paramFields = mutableMapOf<String, JTextField>()
    private val mimicCheckbox = JCheckBox("Mimic Real Data", true)
    private val countSpinner = JSpinner(SpinnerNumberModel(10, 1, 100, 1))

    init {
        border = EmptyBorder(4, 0, 4, 0)
        val scrollPane = JBScrollPane(contentPanel)
        scrollPane.border = null
        add(scrollPane, BorderLayout.CENTER)
        setupListeners()
        showEmptyState()
    }

    fun update(metadata: WidgetMetadata?, config: DataMimicConfig?) {
        contentPanel.removeAll()
        paramFields.clear()
        if (metadata == null) {
            showEmptyState()
            return
        }
        var row = 0

        addSectionHeader("Constructor Params", row++)
        for (param in metadata.constructorParams) {
            row = addParamField(param, row)
        }
        addSeparator(row++)

        addSectionHeader("List Data", row++)
        mimicCheckbox.isSelected = config?.enabled ?: true
        addRow(mimicCheckbox, row++)
        val countPanel = JBPanel<JBPanel<*>>(BorderLayout())
        countPanel.add(JLabel("Items:"), BorderLayout.WEST)
        countPanel.add(countSpinner, BorderLayout.CENTER)
        countSpinner.value = config?.itemCount ?: 10
        gbc.gridy = row++
        contentPanel.add(countPanel, gbc)
        addSeparator(row++)

        addSectionHeader("Actions", row++)
        val resetBtn = JButton("Reset All")
        resetBtn.addActionListener { onReset() }
        gbc.gridy = row++
        contentPanel.add(resetBtn, gbc)

        contentPanel.revalidate()
        contentPanel.repaint()
    }

    fun showEmptyState() {
        contentPanel.removeAll()
        var row = 0
        addSectionHeader("No widget selected", row++)
        addLabel("Select a widget to", row++)
        addLabel("edit properties", row++)
        contentPanel.revalidate()
        contentPanel.repaint()
    }

    private fun addParamField(param: ParameterInstantiationPlan, startRow: Int): Int {
        var row = startRow
        addLabel("${param.name} (${param.type}):", row++)

        val field = JTextField(param.suggestedValue ?: "", 20)
        paramFields[param.name] = field
        field.addActionListener {
            onParamChanged(param.name, field.text)
        }
        gbc.gridy = row++
        contentPanel.add(field, gbc)

        if (param.isRequired) {
            addLabel("  required", row++)
        }
        return row
    }

    private fun addSectionHeader(text: String, gridY: Int) {
        gbc.gridy = gridY
        val label = JLabel(text).apply {
            font = font.deriveFont(Font.BOLD, font.size - 1f)
        }
        contentPanel.add(label, gbc)
    }

    private fun addLabel(text: String, gridY: Int) {
        gbc.gridy = gridY
        contentPanel.add(JLabel(text), gbc)
    }

    private fun addRow(component: java.awt.Component, gridY: Int) {
        gbc.gridy = gridY
        contentPanel.add(component, gbc)
    }

    private fun addSeparator(gridY: Int) {
        gbc.gridy = gridY
        contentPanel.add(JSeparator(SwingConstants.HORIZONTAL), gbc)
    }

    private fun setupListeners() {
        mimicCheckbox.addActionListener {
            onMimicToggled(mimicCheckbox.isSelected)
        }
        countSpinner.addChangeListener {
            onCountChanged(countSpinner.value as Int)
        }
    }

    fun getParamValues(): Map<String, String> {
        return paramFields.mapValues { it.value.text }
    }
}
