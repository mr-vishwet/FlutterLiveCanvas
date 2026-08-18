package com.fluttercanvas.ai

import com.fluttercanvas.core.Logging
import java.util.prefs.Preferences

class AiApiKeyManager {

    companion object {
        private val prefs = Preferences.userRoot().node("fluttercanvas.ai")
    }

    fun getApiKey(): String? {
        val key = prefs.get("api-key", null)
        return if (key.isNullOrBlank()) null else key
    }

    fun setApiKey(apiKey: String) {
        prefs.put("api-key", apiKey)
        Logging.info("AI API key saved")
    }

    fun clearApiKey() {
        prefs.remove("api-key")
        Logging.info("AI API key cleared")
    }

    fun hasApiKey(): Boolean {
        return getApiKey() != null
    }

    fun getProviderName(): String {
        return prefs.get("provider", "openai")
    }

    fun setProviderName(provider: String) {
        prefs.put("provider", provider)
    }
}
