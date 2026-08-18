package com.fluttercanvas.ui

import com.intellij.ui.components.JBPanel
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.panel
import com.fluttercanvas.preview.ConstructorPlan
import com.fluttercanvas.preview.DependencyPlan
import com.fluttercanvas.preview.InstantiationStatus
import com.fluttercanvas.preview.ParameterInstantiationPlan
import com.fluttercanvas.preview.WrapperRequirement
import java.awt.BorderLayout
import java.awt.FlowLayout
import javax.swing.*
import javax.swing.border.EmptyBorder

class SetupCardPanel(
    private val constructorPlan: ConstructorPlan,
    private val dependencyPlan: DependencyPlan? = null,
    private val onApprove: (Map<String, String>) -> Unit,
    private val onReject: () -> Unit,
) : JBPanel<JBPanel<*>>(BorderLayout()) {

    private val paramFields = mutableMapOf<String, JTextField>()
    private val dependencyToggles = mutableMapOf<String, JCheckBox>()

    init {
        border = EmptyBorder(12, 12, 12, 12)
        buildUI()
    }

    private fun buildUI() {
        val header = buildHeader()
        add(header, BorderLayout.NORTH)

        val centerPanel = JBPanel<JBPanel<*>>(BorderLayout())
        val formPanel = buildFormPanel()
        centerPanel.add(formPanel, BorderLayout.CENTER)

        if (dependencyPlan != null && dependencyPlan.wrappers.isNotEmpty()) {
            val depSection = buildDependencySection(dependencyPlan.wrappers)
            centerPanel.add(depSection, BorderLayout.SOUTH)
        }

        add(centerPanel, BorderLayout.CENTER)
        add(buildButtonPanel(), BorderLayout.SOUTH)

        if (constructorPlan.warnings.isNotEmpty()) {
            val warningLabel = JLabel("<html><p style='color:#E65100;'>" +
                constructorPlan.warnings.joinToString("<br>") + "</p></html>")
            add(warningLabel, BorderLayout.BEFORE_FIRST_LINE)
        }
    }

    private fun buildHeader(): JComponent {
        val isBlocked = constructorPlan.status == InstantiationStatus.Blocked
        val title = if (isBlocked) "Cannot Auto-Preview" else "Preview Setup Required"
        val subtitle = if (isBlocked) {
            "Some required parameters cannot be auto-generated."
        } else {
            "This widget needs configuration. Review and approve the values below."
        }

        return JLabel("<html><h3>$title</h3><p>$subtitle</p></html>")
    }

    private fun buildFormPanel(): JComponent {
        return panel {
            val guidedParams = constructorPlan.parameters.filter { it.isRequired && !it.hasDefault }
            val autoParams = constructorPlan.parameters.filter { it.hasDefault || !it.isRequired }
            val modelParams = constructorPlan.parameters.filter { it.isModel }

            if (guidedParams.isEmpty() && autoParams.isNotEmpty() && modelParams.isEmpty()) {
                row {
                    label("All parameters have defaults — preview can auto-instantiate.")
                        .align(AlignX.FILL)
                }
            }

            for (param in guidedParams) {
                if (param.isModel) continue
                row {
                    label("${param.name} (${param.type}):")
                        .align(AlignX.LEFT)
                }
                row {
                    val field = JTextField(param.suggestedValue ?: "", 30)
                    if (param.paramHints.isNotEmpty()) {
                        field.toolTipText = param.paramHints.joinToString(" | ")
                    }
                    paramFields[param.name] = field
                    cell(field)
                        .align(AlignX.FILL)
                }
            }

            if (modelParams.isNotEmpty()) {
                row {
                    val modelCount = modelParams.count { it.recursiveChildren.isNotEmpty() }
                    val flatCount = modelParams.count { it.recursiveChildren.isEmpty() }
                    label("<html><b>Model Dependencies</b> — " +
                        "${modelCount} resolved, ${flatCount} unresolved</html>")
                        .align(AlignX.FILL)
                }
                for (param in modelParams) {
                    val status = if (param.recursiveChildren.isNotEmpty()) {
                        "Resolved (${param.recursiveChildren.size} fields)"
                    } else {
                        "Unresolved"
                    }
                    row {
                        label("  ${param.name}: $status")
                            .comment(param.type)
                    }
                    if (param.recursiveChildren.isNotEmpty()) {
                        for (child in param.recursiveChildren.take(4)) {
                            row {
                                label("    ↳ ${child.name}: ${child.suggestedValue ?: "(default)"}")
                                    .comment(child.type)
                            }
                        }
                        if (param.recursiveChildren.size > 4) {
                            row {
                                label("    ... and ${param.recursiveChildren.size - 4} more fields")
                                    .comment("")
                            }
                        }
                    }
                }
            }

            if (autoParams.isNotEmpty()) {
                row {
                    label("Optional parameters (using defaults):")
                        .align(AlignX.FILL)
                }
                for (param in autoParams.take(8)) {
                    row {
                        label("  ${param.name}: ${param.suggestedValue ?: "(default)"}")
                            .comment(param.type)
                    }
                }
                if (autoParams.size > 8) {
                    row {
                        label("  ... and ${autoParams.size - 8} more optional params")
                            .comment("")
                    }
                }
            }
        }
    }

    private fun buildDependencySection(wrappers: List<WrapperRequirement>): JComponent {
        return JBPanel<JBPanel<*>>(BorderLayout()).apply {
            border = BorderFactory.createTitledBorder("Dependency Providers")

            val depPanel = panel {
                for (wrapper in wrappers) {
                    row {
                        val cb = JCheckBox(wrapper.description, true)
                        dependencyToggles[wrapper.typeName + wrapper.framework.name] = cb
                        cell(cb)
                            .align(AlignX.LEFT)
                    }
                }
            }
            add(depPanel, BorderLayout.CENTER)

            val mockHint = JLabel("<html><p style='color:#666;font-size:11px;'>" +
                "Generated mocks will be created for checked dependencies. Uncheck to skip.</p></html>")
            add(mockHint, BorderLayout.SOUTH)
        }
    }

    private fun buildButtonPanel(): JComponent {
        val buttonPanel = JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.RIGHT))
        val approveButton = JButton("Generate Preview")
        val editButton = JButton("Edit Values")
        val rejectButton = JButton("Cancel")

        approveButton.addActionListener {
            val values = paramFields.mapValues { it.value.text }
            onApprove(values)
        }
        editButton.addActionListener {
            paramFields.values.forEach { it.isEditable = true }
        }
        rejectButton.addActionListener {
            onReject()
        }

        if (paramFields.isEmpty()) {
            buttonPanel.add(approveButton)
        } else {
            buttonPanel.add(editButton)
            buttonPanel.add(approveButton)
            buttonPanel.add(rejectButton)
        }

        return buttonPanel
    }

    fun getParamValues(): Map<String, String> {
        return paramFields.mapValues { it.value.text }
    }

    fun getEnabledDependencies(): List<String> {
        return dependencyToggles.filter { it.value.isSelected }.keys.toList()
    }
}
