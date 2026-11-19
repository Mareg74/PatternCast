package com.patterncast.core.frame

import com.patterncast.core.color.Rgb
import kotlin.test.Test
import kotlin.test.assertEquals

class FrameBufferTest {
    @Test
    fun writesInsideAndDropsOutside() {
        val buffer = FrameBuffer(2, 2)
        buffer.fill(Rgb(0, 0, 0))
        buffer.set(1, 0, Rgb(255, 0, 0))
        buffer.set(-1, 0, Rgb(0, 255, 0))
        buffer.set(2, 0, Rgb(0, 0, 255))
        assertEquals(Rgb(255, 0, 0), buffer.get(1, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
    }
}
