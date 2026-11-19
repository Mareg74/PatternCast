package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class RatioPatternTest {
    @Test
    fun squareOnWideFrameIsCentered() {
        val buffer = FrameBuffer(10, 4)
        drawRatio(buffer, RatioParams(Aspect.R1_1, Rgb(255, 255, 255), Rgb(0, 0, 0)))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(3, 0))
    }
}