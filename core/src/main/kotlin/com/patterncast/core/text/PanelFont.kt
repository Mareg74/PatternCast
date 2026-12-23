package com.patterncast.core.text

internal const val PANEL_MARGIN = 3

class LabelMask(
    val width: Int,
    val height: Int,
    private val alpha: IntArray,
) {
    fun at(x: Int, y: Int): Int {
        if (x !in 0 until width || y !in 0 until height) return 0
        return alpha[y * width + x]
    }

    companion object {
        val EMPTY = LabelMask(0, 0, IntArray(0))
    }
}

fun interface PanelFont {
    fun mask(text: String, boxW: Int, boxH: Int): LabelMask
}

object PanelFonts {
    var current: PanelFont = PanelFont { _, _, _ -> LabelMask.EMPTY }
}
