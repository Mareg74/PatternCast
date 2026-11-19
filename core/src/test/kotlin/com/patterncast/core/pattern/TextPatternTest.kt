package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class TextPatternTest {
    @Test
    fun digitOneLightsItsGlyphAndClips() {
        val buffer = FrameBuffer(4, 8)
        drawText(buffer, TextParams("1", 8, Rgb(255, 255, 255), false, Rgb(0, 0, 0), Anchor.TOP_LEFT, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(3, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
    }

    @Test
    fun plateCoversOnlyTheTextBlock() {
        val buffer = FrameBuffer(16, 8)
        drawText(buffer, TextParams(" ", 8, Rgb(255, 0, 0), true, Rgb(0, 0, 255), Anchor.TOP_LEFT, 0))
        assertEquals(Rgb(0, 0, 255), buffer.get(0, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(8, 0))
    }
}
