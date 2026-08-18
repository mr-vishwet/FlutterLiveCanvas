package com.fluttercanvas.discovery

import java.io.File

data class ProjectDependencies(
    val packageName: String? = null,
    val hasFirebaseCore: Boolean = false,
    val hasFirebaseAnalytics: Boolean = false,
    val hasFirebaseMessaging: Boolean = false,
    val hasFirebaseAuth: Boolean = false,
    val hasFirestore: Boolean = false,
    val hasSharedPreferences: Boolean = false,
    val hasHive: Boolean = false,
    val hasSqflite: Boolean = false,
    val hasFlutterBloc: Boolean = false,
    val hasProvider: Boolean = false,
    val hasRiverpod: Boolean = false,
    val hasGetIt: Boolean = false,
    val hasEasyLocalization: Boolean = false,
    val hasSupabase: Boolean = false,
    val hasGoogleFonts: Boolean = false,
    val hasFlutterSvg: Boolean = false,
    val hasGoRouter: Boolean = false,
    val cacheHelperPath: String? = null,
    val cacheHelperClassName: String? = null,
    val socketHelperPath: String? = null,
    val socketHelperClassName: String? = null,
    val rawDependencies: Set<String> = emptySet(),
) {
    companion object {
        fun parse(projectBasePath: String): ProjectDependencies {
            val file = File(projectBasePath, "pubspec.yaml")
            val deps = mutableSetOf<String>()
            var foundPackageName: String? = null
            
            if (file.exists()) {
                val text = file.readText()
                var inDeps = false

                for (line in text.lines()) {
                    val trimmed = line.trim()
                    if (line.startsWith("name:")) {
                        foundPackageName = line.substringAfter("name:").trim()
                    }
                    if (trimmed == "dependencies:" || trimmed == "dev_dependencies:") {
                        inDeps = true
                        continue
                    }
                    if (inDeps && line.isNotEmpty() && !line.startsWith(" ") && !line.startsWith("\t")) {
                        inDeps = false
                    }
                    if (inDeps && trimmed.contains(":") && !trimmed.startsWith("#")) {
                        val depName = trimmed.substringBefore(":").trim()
                        if (depName.isNotBlank()) deps.add(depName)
                    }
                }
            }

            var foundCachePath: String? = null
            var foundCacheClass: String? = null
            var foundSocketPath: String? = null
            var foundSocketClass: String? = null

            val libDir = File(projectBasePath, "lib")
            if (libDir.exists()) {
                val files = libDir.walkTopDown().filter { f -> f.isFile && f.extension == "dart" }.toList()

                val cacheCandidate = files.firstOrNull { f ->
                    (f.name.contains("cache", ignoreCase = true) || f.name.contains("pref", ignoreCase = true)) &&
                    f.readText().contains("SharedPreferences")
                }
                if (cacheCandidate != null) {
                    foundCachePath = cacheCandidate.absolutePath
                    val content = cacheCandidate.readText()
                    foundCacheClass = when {
                        content.contains("class CacheHelper") -> "CacheHelper"
                        content.contains("class PrefHelper") -> "PrefHelper"
                        content.contains("class PrefsHelper") -> "PrefsHelper"
                        content.contains("class StorageHelper") -> "StorageHelper"
                        else -> null
                    }
                }

                val socketCandidate = files.firstOrNull { f ->
                    (f.name.contains("socket", ignoreCase = true) || f.name.contains("websocket", ignoreCase = true)) ||
                    f.readText().contains("class SocketManager") || f.readText().contains("class WebSocketService")
                }
                if (socketCandidate != null) {
                    foundSocketPath = socketCandidate.absolutePath
                    val content = socketCandidate.readText()
                    foundSocketClass = when {
                        content.contains("class SocketManager") -> "SocketManager"
                        content.contains("class WebSocketService") -> "WebSocketService"
                        content.contains("class WebsocketService") -> "WebsocketService"
                        content.contains("class SocketService") -> "SocketService"
                        else -> null
                    }
                }
            }

            return ProjectDependencies(
                packageName = foundPackageName,
                hasFirebaseCore = deps.contains("firebase_core"),
                hasFirebaseAnalytics = deps.contains("firebase_analytics"),
                hasFirebaseMessaging = deps.contains("firebase_messaging"),
                hasFirebaseAuth = deps.contains("firebase_auth"),
                hasFirestore = deps.contains("cloud_firestore"),
                hasSharedPreferences = deps.contains("shared_preferences"),
                hasHive = deps.contains("hive") || deps.contains("hive_flutter"),
                hasSqflite = deps.contains("sqflite"),
                hasFlutterBloc = deps.contains("flutter_bloc") || deps.contains("bloc"),
                hasProvider = deps.contains("provider"),
                hasRiverpod = deps.contains("flutter_riverpod") || deps.contains("hooks_riverpod"),
                hasGetIt = deps.contains("get_it"),
                hasEasyLocalization = deps.contains("easy_localization"),
                hasSupabase = deps.contains("supabase_flutter"),
                hasGoogleFonts = deps.contains("google_fonts"),
                hasFlutterSvg = deps.contains("flutter_svg"),
                hasGoRouter = deps.contains("go_router"),
                cacheHelperPath = foundCachePath,
                cacheHelperClassName = foundCacheClass,
                socketHelperPath = foundSocketPath,
                socketHelperClassName = foundSocketClass,
                rawDependencies = deps
            )
        }
    }
}
