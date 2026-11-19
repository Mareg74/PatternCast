package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class CheckerPatternTest {
    @Test
    fun cellsAlternate() {
        val buffer = FrameBuffer(2, 1)
        drawChecker(buffer, CheckerParams(1, Rgb(255, 255, 255), Rgb(0, 0, 0), true))
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(1, 0))
    }
}