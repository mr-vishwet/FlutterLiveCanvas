package com.fluttercanvas.preview

import com.intellij.openapi.project.Project
import com.fluttercanvas.core.Logging

data class PreviewSession(
    val widgetName: String,
    val filePath: String,
    val plan: PreviewPlan,
    val timestamp: Long = System.currentTimeMillis(),
    val renderCount: Int = 0,
)

class PreviewSessionManager(private val project: Project) {

    private val sessions = mutableListOf<PreviewSession>()
    private var currentSession: PreviewSession? = null

    fun startSession(plan: PreviewPlan): PreviewSession {
        val session = PreviewSession(
            widgetName = plan.widgetCandidate.name,
            filePath = plan.widgetCandidate.filePath,
            plan = plan,
        )
        sessions.add(session)
        currentSession = session
        Logging.info("Preview session started: ${session.widgetName}")
        return session
    }

    fun endCurrentSession() {
        currentSession = null
        Logging.info("Preview session ended")
    }

    fun getCurrentSession(): PreviewSession? = currentSession

    fun getSessions(): List<PreviewSession> = sessions.toList()

    fun clearSessions() {
        sessions.clear()
        currentSession = null
        Logging.info("All preview sessions cleared")
    }

    fun recordRender() {
        currentSession?.let {
            val idx = sessions.indexOf(it)
            if (idx >= 0) {
                sessions[idx] = it.copy(renderCount = it.renderCount + 1)
            }
        }
    }

    companion object {
        private const val MAX_SESSIONS = 50
    }
}
