package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class SolidPatternTest {
    @Test
    fun defaultIsWhiteInFullRange() {
        val params = defaultParams(PatternId.SOLID, 4, 4, ColorRange.FULL) as SolidParams
        val buffer = FrameBuffer(4, 4)
        drawSolid(buffer, params, ColorRange.FULL)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
    }

    @Test
    fun customRedIsMappedInLimitedRange() {
        val buffer = FrameBuffer(1, 1)
        drawSolid(buffer, SolidParams(SolidChoice.CUSTOM, Rgb(255, 0, 0)), ColorRange.LIMITED)
        assertEquals(Rgb(235, 16, 16), buffer.get(0, 0))
    }

    @Test
    fun textDefaultNamesTheApp() {
        val params = defaultParams(PatternId.TEXT, 3840, 2160, ColorRange.FULL) as TextParams
        assertEquals("PATTERNCAST\nDEV BY MAREG74", params.text)
        assertEquals(48, params.sizePx)
        assertEquals(Anchor.CENTER, params.anchor)
        assertEquals(32, params.marginPx)
    }
}
