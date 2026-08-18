package com.fluttercanvas.ui

import com.intellij.openapi.project.Project
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextField
import com.fluttercanvas.plugin.FlutterCanvasProjectService
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Dimension
import java.awt.FlowLayout
import javax.swing.*
import javax.swing.border.EmptyBorder
import javax.swing.event.DocumentEvent
import javax.swing.event.DocumentListener

class LogsPage(private val project: Project) : JBPanel<LogsPage>(BorderLayout()) {

    private val service = FlutterCanvasProjectService.getInstance(project)

    private val textArea = JTextArea()
    private val filterField = JBTextField(15)
    
    private val allLogs = mutableListOf<String>()

    init {
        background = JBColor(Color(0x1E1E1E), Color(0x1E1E1E))
        
        textArea.isEditable = false
        textArea.background = JBColor(Color(0x1E1E1E), Color(0x1E1E1E))
        textArea.foreground = JBColor(Color(0xCCCCCC), Color(0xCCCCCC))
        textArea.font = UIManager.getFont("TextField.font")?.deriveFont(11f) ?: textArea.font
        textArea.border = EmptyBorder(8, 8, 8, 8)
        textArea.lineWrap = true
        textArea.wrapStyleWord = true

        val scrollPane = JBScrollPane(textArea)
        scrollPane.border = null

        add(buildToolbar(), BorderLayout.NORTH)
        add(scrollPane, BorderLayout.CENTER)

        // Listen for logs from the runtime manager
        service.runtimeManager.addLogListener { logLine ->
            SwingUtilities.invokeLater {
                allLogs.add(logLine)
                if (passesFilter(logLine)) {
                    textArea.append(logLine + "\n")
                    textArea.caretPosition = textArea.document.length
                }
            }
        }
    }

    private fun buildToolbar(): JPanel {
        val bar = JPanel(FlowLayout(FlowLayout.LEFT, 10, 5))
        bar.background = JBColor(Color(0x252525), Color(0x252525))
        bar.border = BorderFactory.createMatteBorder(0, 0, 1, 0, JBColor(Color(0x3A3A3A), Color(0x3A3A3A)))

        val clearBtn = JButton("Clear").apply {
            putClientProperty("JButton.buttonType", "borderless")
            addActionListener { clearLogs() }
        }

        val stopBtn = JButton("Stop").apply {
            putClientProperty("JButton.buttonType", "borderless")
            foreground = JBColor.RED
            addActionListener { 
                service.runtimeManager.disposeRuntime()
                textArea.append("--- Preview Stopped ---\n")
            }
        }

        filterField.emptyText.text = "Filter..."
        filterField.document.addDocumentListener(object : DocumentListener {
            override fun insertUpdate(e: DocumentEvent?) = applyFilter()
            override fun removeUpdate(e: DocumentEvent?) = applyFilter()
            override fun changedUpdate(e: DocumentEvent?) = applyFilter()
        })

        bar.add(clearBtn)
        bar.add(stopBtn)
        bar.add(Box.createRigidArea(Dimension(10, 0)))
        bar.add(filterField)

        return bar
    }

    private fun passesFilter(log: String): Boolean {
        val text = filterField.text
        if (text.isNullOrBlank()) return true
        return log.contains(text, ignoreCase = true)
    }

    private fun applyFilter() {
        textArea.text = ""
        val text = filterField.text
        if (text.isNullOrBlank()) {
            textArea.text = allLogs.joinToString("\n") + if (allLogs.isNotEmpty()) "\n" else ""
        } else {
            val filtered = allLogs.filter { it.contains(text, ignoreCase = true) }
            textArea.text = filtered.joinToString("\n") + if (filtered.isNotEmpty()) "\n" else ""
        }
    }

    private fun clearLogs() {
        allLogs.clear()
        textArea.text = ""
    }
}
