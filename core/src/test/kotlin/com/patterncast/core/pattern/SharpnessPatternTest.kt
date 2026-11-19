package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class SharpnessPatternTest {
    @Test
    fun verticalAlternatesFromWhite() {
        val buffer = FrameBuffer(2, 1)
        drawSharpness(buffer, SharpnessParams(SharpnessAxis.VERTICAL), ColorRange.FULL)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(1, 0))
    }

    @Test
    fun limitedWhiteIs235() {
        val buffer = FrameBuffer(1, 1)
        drawSharpness(buffer, SharpnessParams(SharpnessAxis.VERTICAL), ColorRange.LIMITED)
        assertEquals(Rgb(235, 235, 235), buffer.get(0, 0))
    }

    @Test
    fun splitChangesRuleAtHalfWidth() {
        val buffer = FrameBuffer(4, 2)
        drawSharpness(buffer, SharpnessParams(SharpnessAxis.SPLIT), ColorRange.FULL)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 1))
        assertEquals(Rgb(0, 0, 0), buffer.get(2, 1))
    }
}