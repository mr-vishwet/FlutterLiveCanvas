package com.fluttercanvas.preview

data class MatrixConfig(
    val enabled: Boolean = false,
    val tileCount: TileCount = TileCount.Single,
    val tiles: List<MatrixTile> = listOf(MatrixTile()),
)

data class MatrixTile(
    val devicePreset: String = "pixel_8",
    val orientation: String = "portrait",
    val themeMode: String = "light",
    val locale: String = "en",
    val textScale: Double = 1.0,
    val statePreset: String = "default",
    val label: String = "",
)

enum class TileCount(val columns: Int, val rows: Int, val label: String) {
    Single(1, 1, "1"),
    Compare(2, 1, "2"),
    Matrix(3, 1, "3"),
    Grid4(2, 2, "4"),
    Grid6(3, 2, "6"),
    Grid9(3, 3, "9"),
    ;

    fun totalTiles(): Int = columns * rows
}

data class AccessibilityConfig(
    val textScale: Double = 1.0,
    val highContrast: Boolean = false,
    val forceRtl: Boolean = false,
    val showTapTargets: Boolean = false,
    val showOverflow: Boolean = false,
    val showSemantics: Boolean = false,
    val colorBlindnessMode: String = "none",
    val boldText: Boolean = false,
    val reduceMotion: Boolean = false,
)
