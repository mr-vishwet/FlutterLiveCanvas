package com.fluttercanvas.ui

import com.intellij.openapi.ui.DialogWrapper
import com.fluttercanvas.preview.ConstructorPlan
import com.fluttercanvas.preview.DependencyPlan
import javax.swing.JComponent

/**
 * Wraps [SetupCardPanel] inside an IntelliJ [DialogWrapper] so it appears as
 * a proper modal dialog instead of being embedded inside the canvas panel.
 */
class SetupCardDialog(
    private val constructorPlan: ConstructorPlan,
    private val dependencyPlan: DependencyPlan?,
    private val onApprove: (Map<String, String>) -> Unit,
) : DialogWrapper(true) {

    private lateinit var card: SetupCardPanel

    init {
        title = "Flutter Canvas – Preview Setup"
        init()
    }

    override fun createCenterPanel(): JComponent {
        card = SetupCardPanel(
            constructorPlan = constructorPlan,
            dependencyPlan  = dependencyPlan,
            onApprove       = { values ->
                onApprove(values)
                close(OK_EXIT_CODE)
            },
            onReject        = { close(CANCEL_EXIT_CODE) },
        )
        return card
    }


}
