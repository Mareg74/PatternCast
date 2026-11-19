package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class OverscanPatternTest {
    @Test
    fun fivePercentOnHundredPixelsInsetsFive() {
        val buffer = FrameBuffer(100, 100)
        drawOverscan(buffer, OverscanParams(5, Rgb(255, 255, 255), Rgb(0, 0, 0)))
        assertEquals(Rgb(255, 255, 255), buffer.get(5, 5))
        assertEquals(Rgb(0, 0, 0), buffer.get(6, 6))
    }
}