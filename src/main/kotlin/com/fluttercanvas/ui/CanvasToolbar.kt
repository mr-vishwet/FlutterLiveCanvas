package com.fluttercanvas.ui

/**
 * Retained as a constants-only object so that [PreviewPage] and [SettingsPage]
 * can share the device preset maps without duplicating data.
 *
 * All Swing UI that previously lived here has been moved to:
 *  - [PreviewPage]        — slim action strip on the preview canvas
 *  - [SettingsPage]       — full settings panel (page 2)
 *  - [PreviewActionHelper] — shared start / poll logic
 */
class CanvasToolbar {
    companion object {
        /** Snake-case keys used in dart-define / WebSocket messages. */
        val DEVICE_PRESETS_SNAKE: Map<String, Triple<Int, Int, Double>> = linkedMapOf(
            "pixel_compact"  to Triple(360,  800,  3.0),
            "pixel_8"        to Triple(412,  915,  2.625),
            "samsung_s"      to Triple(360,  780,  3.0),
            "oneplus_large"  to Triple(412,  919,  2.75),
            "android_tablet" to Triple(800,  1280, 2.0),
            "foldable_inner" to Triple(673,  841,  2.5),
            "iphone_compact" to Triple(375,  812,  3.0),
            "iphone_large"   to Triple(430,  932,  3.0),
            "desktop_web"    to Triple(1440, 900,  1.0),
        )

        /** Human-readable display names for the UI combos. */
        val DEVICE_PRESETS: Map<String, Triple<Int, Int, Double>> = linkedMapOf(
            "Pixel Compact"  to Triple(360,  800,  3.0),
            "Pixel 8"        to Triple(412,  915,  2.625),
            "Samsung S"      to Triple(360,  780,  3.0),
            "OnePlus Large"  to Triple(412,  919,  2.75),
            "Android Tablet" to Triple(800,  1280, 2.0),
            "Foldable Inner" to Triple(673,  841,  2.5),
            "iPhone Compact" to Triple(375,  812,  3.0),
            "iPhone Large"   to Triple(430,  932,  3.0),
            "Desktop Web"    to Triple(1440, 900,  1.0),
        )
    }
}
