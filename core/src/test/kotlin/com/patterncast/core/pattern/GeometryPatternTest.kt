package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class GeometryPatternTest {
    @Test
    fun frameUsesOuterPixels() {
        val buffer = FrameBuffer(5, 5)
        drawGeometry(buffer, GeometryParams(false, false, true, false, Rgb(255, 255, 255), Rgb(0, 0, 0)))
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 2))
        assertEquals(Rgb(255, 255, 255), buffer.get(4, 2))
        assertEquals(Rgb(0, 0, 0), buffer.get(2, 2))
    }

    @Test
    fun crossUsesIntegerCenter() {
        val buffer = FrameBuffer(4, 4)
        drawGeometry(buffer, GeometryParams(false, true, false, false, Rgb(255, 0, 0), Rgb(0, 0, 0)))
        assertEquals(Rgb(255, 0, 0), buffer.get(2, 0))
        assertEquals(Rgb(255, 0, 0), buffer.get(0, 2))
    }
}