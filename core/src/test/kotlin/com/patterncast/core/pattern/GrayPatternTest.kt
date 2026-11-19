package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class GrayPatternTest {
    @Test
    fun rampEndpointsAndHalfStep() {
        val buffer = FrameBuffer(3, 1)
        drawGray(buffer, GrayParams(GrayMode.RAMP), ColorRange.FULL)
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
        assertEquals(Rgb(128, 128, 128), buffer.get(1, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(2, 0))
    }

    @Test
    fun widthOneIsBlackBeforeRangeMap() {
        val buffer = FrameBuffer(1, 1)
        drawGray(buffer, GrayParams(GrayMode.RAMP), ColorRange.LIMITED)
        assertEquals(Rgb(16, 16, 16), buffer.get(0, 0))
    }

    @Test
    fun eightStepsHitBlackAndWhite() {
        val buffer = FrameBuffer(8, 1)
        drawGray(buffer, GrayParams(GrayMode.STEPS_8), ColorRange.FULL)
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(7, 0))
    }
}