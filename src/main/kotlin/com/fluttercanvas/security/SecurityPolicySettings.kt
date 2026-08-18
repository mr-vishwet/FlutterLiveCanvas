package com.fluttercanvas.security

import com.intellij.openapi.options.Configurable
import com.intellij.openapi.project.Project
import com.fluttercanvas.plugin.FlutterCanvasProjectService
import javax.swing.JCheckBox
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JTextField
import java.awt.BorderLayout
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import java.awt.Insets
import javax.swing.*

class SecurityPolicySettings(private val project: Project) : Configurable {

    private var mainPanel: JPanel? = null

    private val allowNetworkCheckbox = JCheckBox("Allow Network Access", false)
    private val allowTelemetryCheckbox = JCheckBox("Allow Telemetry", false)
    private val allowExternalBrowserCheckbox = JCheckBox("Allow External Browser", true)
    private val allowEnvPassthroughCheckbox = JCheckBox("Allow Environment Variable Passthrough", false)
    private val allowAiCheckbox = JCheckBox("Allow AI Assistance", false)
    private val allowCodePromotionCheckbox = JCheckBox("Allow Generated Code Promotion", false)
    private val sandboxEnabledCheckbox = JCheckBox("Enable Preview Sandbox", true)
    private val auditLogEnabledCheckbox = JCheckBox("Enable Audit Logging", true)
    private val allowedEnvVarsField = JTextField("", 30)

    override fun getDisplayName(): String = "Flutter Canvas Security"

    override fun getHelpTopic(): String? = null

    override fun createComponent(): JComponent {
        val panel = JPanel(GridBagLayout())
        val gbc = GridBagConstraints()
        gbc.insets = Insets(4, 4, 4, 4)
        gbc.anchor = GridBagConstraints.WEST

        var row = 0

        addHeader(panel, gbc, row, "Network & Runtime")
        row++
        addCheckbox(panel, gbc, row, allowNetworkCheckbox)
        row++
        addCheckbox(panel, gbc, row, allowExternalBrowserCheckbox)
        row++
        addCheckbox(panel, gbc, row, sandboxEnabledCheckbox)
        row++

        addHeader(panel, gbc, row, "Data & Privacy")
        row++
        addCheckbox(panel, gbc, row, allowTelemetryCheckbox)
        row++
        addCheckbox(panel, gbc, row, auditLogEnabledCheckbox)
        row++

        addHeader(panel, gbc, row, "AI & Code Generation")
        row++
        addCheckbox(panel, gbc, row, allowAiCheckbox)
        row++
        addCheckbox(panel, gbc, row, allowCodePromotionCheckbox)
        row++

        addHeader(panel, gbc, row, "Environment")
        row++
        addCheckbox(panel, gbc, row, allowEnvPassthroughCheckbox)
        row++
        addLabel(panel, gbc, row, "Allowed Env Vars (comma-separated):")
        row++
        gbc.gridx = 1
        gbc.fill = GridBagConstraints.HORIZONTAL
        gbc.weightx = 1.0
        panel.add(allowedEnvVarsField, gbc)
        gbc.fill = GridBagConstraints.NONE
        gbc.weightx = 0.0
        row++

        mainPanel = JPanel(BorderLayout())
        mainPanel!!.add(panel, BorderLayout.NORTH)
        return mainPanel!!
    }

    override fun isModified(): Boolean {
        val service = FlutterCanvasProjectService.getInstance(project)
        val policy = service.getSecurityPolicy()
        return allowNetworkCheckbox.isSelected != policy.allowNetwork ||
            allowTelemetryCheckbox.isSelected != policy.allowTelemetry ||
            allowExternalBrowserCheckbox.isSelected != policy.allowExternalBrowser ||
            allowEnvPassthroughCheckbox.isSelected != policy.allowEnvironmentPassthrough ||
            allowAiCheckbox.isSelected != policy.allowAiAssistance ||
            allowCodePromotionCheckbox.isSelected != policy.allowGeneratedCodePromotion ||
            sandboxEnabledCheckbox.isSelected != policy.previewSandboxEnabled ||
            auditLogEnabledCheckbox.isSelected != policy.auditLogEnabled ||
            allowedEnvVarsField.text != policy.allowedEnvVars.joinToString(",")
    }

    override fun apply() {
        val envVars = allowedEnvVarsField.text
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val newPolicy = SecurityPolicy(
            allowNetwork = allowNetworkCheckbox.isSelected,
            allowTelemetry = allowTelemetryCheckbox.isSelected,
            allowExternalBrowser = allowExternalBrowserCheckbox.isSelected,
            allowEnvironmentPassthrough = allowEnvPassthroughCheckbox.isSelected,
            allowAiAssistance = allowAiCheckbox.isSelected,
            allowGeneratedCodePromotion = allowCodePromotionCheckbox.isSelected,
            previewSandboxEnabled = sandboxEnabledCheckbox.isSelected,
            auditLogEnabled = auditLogEnabledCheckbox.isSelected,
            allowedEnvVars = envVars,
        )

        val service = FlutterCanvasProjectService.getInstance(project)
        service.setSecurityPolicy(newPolicy)
    }

    override fun reset() {
        val service = FlutterCanvasProjectService.getInstance(project)
        val policy = service.getSecurityPolicy()
        allowNetworkCheckbox.isSelected = policy.allowNetwork
        allowTelemetryCheckbox.isSelected = policy.allowTelemetry
        allowExternalBrowserCheckbox.isSelected = policy.allowExternalBrowser
        allowEnvPassthroughCheckbox.isSelected = policy.allowEnvironmentPassthrough
        allowAiCheckbox.isSelected = policy.allowAiAssistance
        allowCodePromotionCheckbox.isSelected = policy.allowGeneratedCodePromotion
        sandboxEnabledCheckbox.isSelected = policy.previewSandboxEnabled
        auditLogEnabledCheckbox.isSelected = policy.auditLogEnabled
        allowedEnvVarsField.text = policy.allowedEnvVars.joinToString(",")
    }

    private fun addHeader(panel: JPanel, gbc: GridBagConstraints, row: Int, text: String) {
        gbc.gridx = 0
        gbc.gridy = row
        gbc.gridwidth = 2
        gbc.fill = GridBagConstraints.HORIZONTAL
        panel.add(JLabel("<html><b>$text</b></html>"), gbc)
        gbc.gridwidth = 1
        gbc.fill = GridBagConstraints.NONE
    }

    private fun addCheckbox(panel: JPanel, gbc: GridBagConstraints, row: Int, checkbox: JCheckBox) {
        gbc.gridx = 0
        gbc.gridy = row
        gbc.gridwidth = 2
        panel.add(checkbox, gbc)
        gbc.gridwidth = 1
    }

    private fun addLabel(panel: JPanel, gbc: GridBagConstraints, row: Int, text: String) {
        gbc.gridx = 0
        gbc.gridy = row
        gbc.gridwidth = 1
        panel.add(JLabel(text), gbc)
    }
}
