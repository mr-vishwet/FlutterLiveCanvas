package com.fluttercanvas.ui

import com.intellij.ui.components.JBPanel
import com.intellij.ui.components.JBScrollPane
import java.awt.BorderLayout
import java.awt.Color
import java.awt.FlowLayout
import java.awt.Font
import java.text.SimpleDateFormat
import java.util.Date
import javax.swing.JButton
import javax.swing.JComboBox
import javax.swing.JLabel
import javax.swing.JTextField
import javax.swing.JTextPane
import javax.swing.border.EmptyBorder
import javax.swing.text.SimpleAttributeSet
import javax.swing.text.StyleConstants

data class ConsoleEntry(
    val timestamp: Long = System.currentTimeMillis(),
    val category: String = "lifecycle",
    val severity: String = "info",
    val message: String,
)

class ConsolePanel : JBPanel<JBPanel<*>>(BorderLayout()) {

    private val entries = mutableListOf<ConsoleEntry>()
    private val maxEntries = 500
    private val textPane = JTextPane().apply {
        isEditable = false
        font = Font("Menlo", Font.PLAIN, 11)
        background = Color(0x1E, 0x1E, 0x1E)
        foreground = Color(0xCC, 0xCC, 0xCC)
    }
    private val scrollPane = JBScrollPane(textPane)
    private val filterCombo = JComboBox(arrayOf("All", "Lifecycle", "Generation", "Protocol", "Build", "Render", "Policy"))
    private val searchField = JTextField(15)

    private val dateFormat = SimpleDateFormat("HH:mm:ss.SSS")

    init {
        border = EmptyBorder(4, 0, 4, 0)

        val toolbar = JBPanel<JBPanel<*>>(BorderLayout())
        val leftTools = JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.LEFT, 4, 0))
        leftTools.add(JLabel("Filter:"))
        leftTools.add(filterCombo)
        leftTools.add(JLabel("Search:"))
        leftTools.add(searchField)
        toolbar.add(leftTools, BorderLayout.WEST)

        val clearBtn = JButton("Clear")
        clearBtn.addActionListener { entries.clear(); refresh() }
        toolbar.add(clearBtn, BorderLayout.EAST)

        add(toolbar, BorderLayout.NORTH)
        add(scrollPane, BorderLayout.CENTER)

        filterCombo.addActionListener { refresh() }
        searchField.addActionListener { refresh() }

        addEntry(ConsoleEntry(message = "Flutter Canvas Console ready", category = "lifecycle"))
    }

    fun addEntry(entry: ConsoleEntry) {
        entries.add(entry)
        if (entries.size > maxEntries) {
            entries.removeAt(0)
        }
        if (shouldShow(entry)) {
            appendToPane(entry)
        }
    }

    fun addMessage(category: String, message: String, severity: String = "info") {
        addEntry(ConsoleEntry(category = category, message = message, severity = severity))
    }

    fun clear() {
        entries.clear()
        textPane.text = ""
    }

    private fun shouldShow(entry: ConsoleEntry): Boolean {
        val filter = filterCombo.selectedItem as? String ?: "All"
        if (filter != "All" && !entry.category.equals(filter, ignoreCase = true)) return false

        val query = searchField.text.trim()
        if (query.isNotEmpty() && !entry.message.contains(query, ignoreCase = true)) return false

        return true
    }

    private fun appendToPane(entry: ConsoleEntry) {
        val timeStr = dateFormat.format(Date(entry.timestamp))
        val line = "[$timeStr] [${entry.category.uppercase()}] ${entry.message}\n"

        val doc = textPane.styledDocument
        val attr = SimpleAttributeSet()

        val color = when (entry.severity) {
            "error" -> Color(0xE5, 0x39, 0x35)
            "warn" -> Color(0xFB, 0x8B, 0x00)
            "info" -> Color(0x1E, 0x88, 0xE5)
            else -> Color(0xCC, 0xCC, 0xCC)
        }
        val categoryColor = when (entry.category.lowercase()) {
            "lifecycle" -> Color(0x89, 0x8F, 0x9C)
            "generation" -> Color(0x0D, 0x73, 0x54)
            "protocol" -> Color(0x6F, 0x42, 0xC1)
            "build" -> Color(0xE6, 0x5C, 0x00)
            "render" -> Color(0x09, 0x6D, 0xD6)
            "policy" -> Color(0xBF, 0x40, 0x40)
            else -> Color(0x89, 0x8F, 0x9C)
        }

        StyleConstants.setForeground(attr, categoryColor)
        doc.insertString(doc.length, "[${timeStr}] ", attr)

        StyleConstants.setForeground(attr, color)
        doc.insertString(doc.length, "[${entry.category.uppercase()}] ", attr)

        StyleConstants.setForeground(attr, Color(0xCC, 0xCC, 0xCC))
        doc.insertString(doc.length, "${entry.message}\n", attr)

        textPane.caretPosition = doc.length
    }

    private fun refresh() {
        textPane.text = ""
        for (entry in entries) {
            if (shouldShow(entry)) appendToPane(entry)
        }
    }
}
