package com.fluttercanvas.ui

import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.fluttercanvas.diagnostics.DiagnosticEvent
import com.fluttercanvas.diagnostics.DiagnosticSeverity
import java.awt.BorderLayout
import java.awt.Color
import java.awt.FlowLayout
import java.awt.Font
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Insets
import javax.swing.JButton
import javax.swing.JLabel
import javax.swing.border.EmptyBorder

class DiagnosticsPanel : JBPanel<JBPanel<*>>(BorderLayout()) {

    private val contentPanel = JBPanel<JBPanel<*>>(GridBagLayout())
    private val gbc = GridBagConstraints().apply {
        fill = GridBagConstraints.HORIZONTAL
        anchor = GridBagConstraints.WEST
        insets = Insets(2, 6, 2, 6)
        weightx = 1.0
        gridx = 0
    }

    init {
        border = EmptyBorder(2, 0, 2, 0)
        val scrollPane = JBScrollPane(contentPanel)
        scrollPane.border = null
        add(scrollPane, BorderLayout.CENTER)
        showEmptyState()
    }

    fun update(diagnostics: List<DiagnosticEvent>) {
        contentPanel.removeAll()
        if (diagnostics.isEmpty()) {
            showEmptyState()
            return
        }

        diagnostics.forEachIndexed { index, event ->
            addDiagnosticCard(event, index)
        }

        gbc.gridy = diagnostics.size
        val clearBtn = JButton("Clear All")
        clearBtn.addActionListener { contentPanel.removeAll(); showEmptyState(); revalidate(); repaint() }
        contentPanel.add(clearBtn, gbc)

        contentPanel.revalidate()
        contentPanel.repaint()
    }

    fun showEmptyState() {
        contentPanel.removeAll()
        gbc.gridy = 0
        val label = JLabel("No diagnostics")
        label.foreground = Color.GRAY
        contentPanel.add(label, gbc)
        contentPanel.revalidate()
        contentPanel.repaint()
    }

    private fun addDiagnosticCard(event: DiagnosticEvent, index: Int) {
        val card = JBPanel<JBPanel<*>>(BorderLayout())
        card.border = EmptyBorder(4, 6, 4, 6)

        val severityColor = when (event.code.severity) {
            DiagnosticSeverity.Error -> Color(0xE5, 0x39, 0x35)
            DiagnosticSeverity.Warning -> Color(0xFB, 0x8B, 0x00)
            DiagnosticSeverity.Info -> Color(0x1E, 0x88, 0xE5)
        }

        val severityLabel = JLabel("[${event.code.severity.name}]")
        severityLabel.foreground = severityColor
        severityLabel.font = severityLabel.font.deriveFont(Font.BOLD, 11f)
        card.add(severityLabel, BorderLayout.WEST)

        val centerPanel = JBPanel<JBPanel<*>>(BorderLayout())
        val msgLabel = JLabel(event.message)
        msgLabel.font = msgLabel.font.deriveFont(11f)
        centerPanel.add(msgLabel, BorderLayout.NORTH)

        if (event.fixActions.isNotEmpty()) {
            val actionRow = JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.LEFT, 4, 2))
            for (fix in event.fixActions) {
                val btn = JButton(fix.label)
                btn.font = btn.font.deriveFont(10f)
                btn.toolTipText = fix.description
                actionRow.add(btn)
            }
            centerPanel.add(actionRow, BorderLayout.SOUTH)
        }
        card.add(centerPanel, BorderLayout.CENTER)

        gbc.gridy = index
        contentPanel.add(card, gbc)
    }
}
