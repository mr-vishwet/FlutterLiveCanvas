package com.fluttercanvas.ui

import com.intellij.ui.components.JBPanel
import com.fluttercanvas.preview.MatrixTile
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Cursor
import java.awt.Dimension
import java.awt.Font
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.JLabel
import javax.swing.border.EmptyBorder
import javax.swing.border.LineBorder

class VariantChip(
    private val tile: MatrixTile,
    private val onClick: () -> Unit = {},
    private val onRemove: (() -> Unit)? = null,
) : JBPanel<JBPanel<*>>(BorderLayout()) {

    private val dims = "${tile.devicePreset} | ${tile.themeMode} | ${tile.locale}"

    init {
        border = LineBorder(Color(0x55, 0x55, 0x55), 1, true)
        background = Color(0x2D, 0x2D, 0x2D)
        preferredSize = Dimension(120, 28)
        minimumSize = Dimension(80, 24)
        cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)

        val label = JLabel(dims).apply {
            font = font.deriveFont(Font.PLAIN, 10f)
            foreground = Color(0xBB, 0xBB, 0xBB)
            border = EmptyBorder(2, 6, 2, 6)
        }
        add(label, BorderLayout.CENTER)

        addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                onClick()
            }
            override fun mouseEntered(e: MouseEvent) {
                background = Color(0x3D, 0x3D, 0x3D)
            }
            override fun mouseExited(e: MouseEvent) {
                background = Color(0x2D, 0x2D, 0x2D)
            }
        })
    }
}
