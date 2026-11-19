package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class BoxPatternTest {
    @Test
    fun positionDependsOnTime() {
        assertEquals(0, bounce(0.0, 10, 2))
        assertEquals(4, bounce(4.0, 10, 2))
        assertEquals(4, bounce(12.0, 10, 2))
        val buffer = FrameBuffer(10, 10)
        drawBox(buffer, BoxParams(2, 1.0, Rgb(255, 255, 255), Rgb(0, 0, 0)), 4.0)
        assertEquals(Rgb(255, 255, 255), buffer.get(4, 4))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
    }
}