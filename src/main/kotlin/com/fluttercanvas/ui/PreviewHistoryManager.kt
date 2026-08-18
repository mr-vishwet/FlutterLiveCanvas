package com.fluttercanvas.ui

import com.intellij.ide.util.PropertiesComponent
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.fluttercanvas.core.Logging

data class HistoryEntry(
    val widgetName: String,
    val filePath: String,
    val timestamp: Long = System.currentTimeMillis(),
)

class PreviewHistoryManager(private val projectName: String) {

    private val gson = Gson()
    private val history = mutableListOf<HistoryEntry>()
    private val maxEntries = 20

    private val storageKey = "fluttercanvas.history.$projectName"

    init {
        load()
    }

    fun addEntry(widgetName: String, filePath: String) {
        history.removeAll { it.filePath == filePath && it.widgetName == widgetName }
        history.add(HistoryEntry(widgetName = widgetName, filePath = filePath))
        if (history.size > maxEntries) {
            history.removeAt(0)
        }
        save()
    }

    fun getEntries(): List<HistoryEntry> = history.reversed()

    fun clear() {
        history.clear()
        save()
        Logging.info("Preview history cleared for project: $projectName")
    }

    fun removeEntry(entry: HistoryEntry) {
        history.remove(entry)
        save()
    }

    private fun save() {
        try {
            val json = gson.toJson(history)
            PropertiesComponent.getInstance().setValue(storageKey, json)
        } catch (e: Exception) {
            Logging.warn("Failed to save preview history: ${e.message}")
        }
    }

    private fun load() {
        try {
            val json = PropertiesComponent.getInstance().getValue(storageKey)
            if (json != null) {
                val type = object : TypeToken<List<HistoryEntry>>() {}.type
                val loaded: List<HistoryEntry> = gson.fromJson(json, type)
                history.clear()
                history.addAll(loaded)
            }
        } catch (e: Exception) {
            Logging.warn("Failed to load preview history: ${e.message}")
        }
    }
}
