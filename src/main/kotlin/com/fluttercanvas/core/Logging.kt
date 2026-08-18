package com.fluttercanvas.core

import com.intellij.openapi.diagnostic.Logger

object Logging {
    private val log: Logger = Logger.getInstance("FlutterCanvas")

    fun info(message: String) {
        log.info(message)
    }

    fun warn(message: String) {
        log.warn(message)
    }

    fun error(message: String, throwable: Throwable? = null) {
        log.error(message, throwable)
    }

    fun debug(message: String) {
        log.debug(message)
    }
}
