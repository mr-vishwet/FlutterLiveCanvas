package com.fluttercanvas.ui

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.wm.ToolWindowManager
import com.fluttercanvas.core.Logging

class ToggleToolWindowAction : AnAction() {

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow("Flutter Canvas")
        if (toolWindow != null) {
            if (toolWindow.isVisible) {
                toolWindow.hide()
            } else {
                toolWindow.show()
            }
        } else {
            Logging.warn("Flutter Canvas tool window not found")
        }
    }

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabled = e.project != null
    }

    override fun getActionUpdateThread(): ActionUpdateThread {
        return ActionUpdateThread.BGT
    }
}
