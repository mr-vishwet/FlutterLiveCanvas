package com.fluttercanvas.ui

import com.intellij.ui.components.JBPanel
import com.fluttercanvas.diagnostics.DiagnosticCode
import com.fluttercanvas.diagnostics.DiagnosticSeverity
import com.fluttercanvas.diagnostics.DiagnosticEvent
import com.fluttercanvas.diagnostics.FixItAction
import java.awt.BorderLayout
import java.awt.Color
import java.awt.FlowLayout
import javax.swing.JButton
import javax.swing.JLabel
import javax.swing.border.EmptyBorder

class ErrorOverlayPanel : JBPanel<JBPanel<*>>(BorderLayout()) {

    private val messageLabel = JLabel()
    private val actionPanel = JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.LEFT, 4, 0))
    private var currentDiagnostic: DiagnosticEvent? = null

    init {
        border = EmptyBorder(4, 8, 4, 8)
        isVisible = false

        add(messageLabel, BorderLayout.CENTER)
        add(actionPanel, BorderLayout.EAST)

        messageLabel.font = messageLabel.font.deriveFont(java.awt.Font.BOLD, 12f)
    }

    fun showDiagnostic(event: DiagnosticEvent) {
        currentDiagnostic = event
        messageLabel.text = "[${event.code.severity}] ${event.message}"

        background = when (event.code.severity) {
            DiagnosticSeverity.Error -> Color(0xFF, 0xCC, 0xCC)
            DiagnosticSeverity.Warning -> Color(0xFF, 0xF0, 0xCC)
            DiagnosticSeverity.Info -> Color(0xCC, 0xE0, 0xFF)
        }

        actionPanel.removeAll()
        for (fix in event.fixActions) {
            val btn = JButton(fix.label)
            btn.toolTipText = fix.description
            btn.addActionListener {
                onFixAction(fix.id)
            }
            actionPanel.add(btn)
        }

        isVisible = true
        revalidate()
        repaint()
    }

    fun clear() {
        currentDiagnostic = null
        isVisible = false
        revalidate()
        repaint()
    }

    fun showInfo(message: String) {
        messageLabel.text = message
        background = Color(0xCC, 0xE0, 0xFF)
        actionPanel.removeAll()
        isVisible = true
        revalidate()
        repaint()
    }

    fun showError(message: String) {
        messageLabel.text = message
        background = Color(0xFF, 0xCC, 0xCC)
        actionPanel.removeAll()
        isVisible = true
        revalidate()
        repaint()
    }

    private fun onFixAction(actionId: String) {
        currentDiagnostic?.let { event ->
            when (actionId) {
                "retry", "restart_runtime", "restart" -> {
                    showInfo("Restarting runtime...")
                }
                "generate_mock", "wrap_with_provider" -> {
                    showInfo("Generating wrapper...")
                }
                "hot_restart" -> {
                    showInfo("Hot restarting...")
                }
                else -> {
                    showInfo("Applying fix: $actionId")
                }
            }
        }
    }
}
