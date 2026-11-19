package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class BarsPatternTest {
    @Test
    fun fullBarsArePrimaryOrder() {
        val buffer = FrameBuffer(8, 1)
        drawBars(buffer, BarsParams(BarLevel.FULL), ColorRange.FULL)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
        assertEquals(Rgb(255, 255, 0), buffer.get(1, 0))
        assertEquals(Rgb(0, 255, 255), buffer.get(2, 0))
        assertEquals(Rgb(0, 255, 0), buffer.get(3, 0))
        assertEquals(Rgb(255, 0, 255), buffer.get(4, 0))
        assertEquals(Rgb(255, 0, 0), buffer.get(5, 0))
        assertEquals(Rgb(0, 0, 255), buffer.get(6, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(7, 0))
    }

    @Test
    fun seventyFiveWhiteIs191BeforeLimitedMap() {
        val full = FrameBuffer(8, 1)
        drawBars(full, BarsParams(BarLevel.SEVENTY_FIVE), ColorRange.FULL)
        assertEquals(Rgb(191, 191, 191), full.get(0, 0))
        val limited = FrameBuffer(8, 1)
        drawBars(limited, BarsParams(BarLevel.SEVENTY_FIVE), ColorRange.LIMITED)
        assertEquals(Rgb(180, 180, 180), limited.get(0, 0))
        assertEquals(Rgb(16, 16, 16), limited.get(7, 0))
    }
}