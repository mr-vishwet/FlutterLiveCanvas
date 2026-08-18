package com.fluttercanvas.plugin

import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.editor.event.DocumentListener
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.StartupActivity
import com.intellij.openapi.vfs.VirtualFile
import com.fluttercanvas.core.Logging

class PluginBootstrap : StartupActivity.DumbAware {

    override fun runActivity(project: Project) {
        if (!isFlutterProject(project)) {
            Logging.info("Not a Flutter project – Flutter Canvas inactive for: ${project.name}")
            return
        }
        Logging.info("Flutter project detected: ${project.name}")
        val service = FlutterCanvasProjectService.getInstance(project)
        val autoPreview = AutoPreviewController(project)

        EditorFactory.getInstance().eventMulticaster.addDocumentListener(object : DocumentListener {
            override fun documentChanged(event: DocumentEvent) {
                val file = FileDocumentManager.getInstance().getFile(event.document) ?: return
                val plan = service.currentPreviewPlan ?: return
                if (file.path == plan.widgetCandidate.filePath) {
                    service.runtimeManager.requestHotReload()
                }
            }
        }, project)

        // Register file change listener for auto-preview updates
        val bus = project.messageBus
        bus.connect().subscribe(FileEditorManagerListener.FILE_EDITOR_MANAGER, object : FileEditorManagerListener {
            override fun selectionChanged(event: com.intellij.openapi.fileEditor.FileEditorManagerEvent) {
                event.newFile?.let(autoPreview::preview)
            }

            override fun fileOpened(source: com.intellij.openapi.fileEditor.FileEditorManager, file: VirtualFile) {
                if (file.name.endsWith(".dart")) {
                    Logging.debug("Dart file opened: ${file.name}")
                    autoPreview.preview(file)
                }
            }

            override fun fileClosed(source: com.intellij.openapi.fileEditor.FileEditorManager, file: VirtualFile) {
                if (file.name.endsWith(".dart")) {
                    Logging.debug("Dart file closed: ${file.name}")
                }
            }
        })

        Logging.info("File change listeners registered for: ${project.name}")
    }

    private fun isFlutterProject(project: Project): Boolean {
        val baseDir = project.basePath ?: return false
        val pubspecFile = java.io.File(baseDir, "pubspec.yaml")
        if (!pubspecFile.exists()) return false
        val content = pubspecFile.readText()
        return content.contains("flutter:")
    }
}
