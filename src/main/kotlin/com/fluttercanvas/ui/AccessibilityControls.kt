package com.fluttercanvas.ui

import com.intellij.ui.components.JBPanel
import com.fluttercanvas.preview.AccessibilityConfig
import java.awt.BorderLayout
import java.awt.FlowLayout
import java.util.Dictionary
import java.util.Hashtable
import javax.swing.*

class AccessibilityControls(
    private val onConfigChanged: (AccessibilityConfig) -> Unit = {},
) : JBPanel<JBPanel<*>>(BorderLayout()) {

    private val textScaleSlider = JSlider(JSlider.HORIZONTAL, 50, 300, 100)
    private val highContrastCheckbox = JCheckBox("High Contrast", false)
    private val forceRtlCheckbox = JCheckBox("Force RTL", false)
    private val tapTargetsCheckbox = JCheckBox("Show Tap Targets", false)
    private val overflowCheckbox = JCheckBox("Show Overflow", false)
    private val semanticsCheckbox = JCheckBox("Show Semantics", false)
    private val boldTextCheckbox = JCheckBox("Bold Text", false)
    private val reduceMotionCheckbox = JCheckBox("Reduce Motion", false)
    private val colorBlindnessCombo = JComboBox(arrayOf(
        "None", "Protanopia", "Deuteranopia", "Tritanopia", "Achromatopsia",
    ))

    private val resetButton = JButton("Reset All")

    private var currentConfig: AccessibilityConfig = AccessibilityConfig()

    init {
        buildUI()
        wireActions()
    }

    private fun buildUI() {
        val centerPanel = JBPanel<JBPanel<*>>()
        centerPanel.layout = BoxLayout(centerPanel, BoxLayout.Y_AXIS)
        centerPanel.border = BorderFactory.createEmptyBorder(8, 8, 8, 8)

        centerPanel.add(JLabel("Text Scale: ${textScaleSlider.value}%"))
        textScaleSlider.majorTickSpacing = 50
        textScaleSlider.minorTickSpacing = 10
        textScaleSlider.paintTicks = true
        textScaleSlider.paintLabels = true
        val labelTable = Hashtable<Int, JLabel>()
        labelTable[50] = JLabel("0.5x")
        labelTable[100] = JLabel("1x")
        labelTable[200] = JLabel("2x")
        labelTable[300] = JLabel("3x")
        textScaleSlider.labelTable = labelTable
        centerPanel.add(textScaleSlider)

        centerPanel.add(Box.createVerticalStrut(8))

        centerPanel.add(JLabel("Color Blindness Simulation:"))
        centerPanel.add(colorBlindnessCombo)

        centerPanel.add(Box.createVerticalStrut(8))

        centerPanel.add(highContrastCheckbox)
        centerPanel.add(forceRtlCheckbox)
        centerPanel.add(tapTargetsCheckbox)
        centerPanel.add(overflowCheckbox)
        centerPanel.add(semanticsCheckbox)
        centerPanel.add(boldTextCheckbox)
        centerPanel.add(reduceMotionCheckbox)

        centerPanel.add(Box.createVerticalStrut(8))

        val resetPanel = JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.RIGHT))
        resetPanel.add(resetButton)
        centerPanel.add(resetPanel)

        add(centerPanel, BorderLayout.CENTER)
    }

    private fun wireActions() {
        val updateListener = { updateConfig() }

        textScaleSlider.addChangeListener { updateListener() }
        highContrastCheckbox.addActionListener { updateListener() }
        forceRtlCheckbox.addActionListener { updateListener() }
        tapTargetsCheckbox.addActionListener { updateListener() }
        overflowCheckbox.addActionListener { updateListener() }
        semanticsCheckbox.addActionListener { updateListener() }
        boldTextCheckbox.addActionListener { updateListener() }
        reduceMotionCheckbox.addActionListener { updateListener() }
        colorBlindnessCombo.addActionListener { updateListener() }

        resetButton.addActionListener {
            setConfig(AccessibilityConfig())
            updateListener()
        }
    }

    private fun updateConfig() {
        currentConfig = AccessibilityConfig(
            textScale = textScaleSlider.value / 100.0,
            highContrast = highContrastCheckbox.isSelected,
            forceRtl = forceRtlCheckbox.isSelected,
            showTapTargets = tapTargetsCheckbox.isSelected,
            showOverflow = overflowCheckbox.isSelected,
            showSemantics = semanticsCheckbox.isSelected,
            colorBlindnessMode = (colorBlindnessCombo.selectedItem as? String)?.lowercase() ?: "none",
            boldText = boldTextCheckbox.isSelected,
            reduceMotion = reduceMotionCheckbox.isSelected,
        )
        onConfigChanged(currentConfig)
    }

    fun setConfig(config: AccessibilityConfig) {
        currentConfig = config
        textScaleSlider.value = (config.textScale * 100).toInt()
        highContrastCheckbox.isSelected = config.highContrast
        forceRtlCheckbox.isSelected = config.forceRtl
        tapTargetsCheckbox.isSelected = config.showTapTargets
        overflowCheckbox.isSelected = config.showOverflow
        semanticsCheckbox.isSelected = config.showSemantics
        boldTextCheckbox.isSelected = config.boldText
        reduceMotionCheckbox.isSelected = config.reduceMotion
        colorBlindnessCombo.selectedItem = config.colorBlindnessMode.replaceFirstChar { it.uppercase() }
    }

    fun getConfig(): AccessibilityConfig = currentConfig
}
