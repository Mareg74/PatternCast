package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.text.glyphRows
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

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

    @Test
    fun spaceBackgroundCanStayOpen() {
        val buffer = FrameBuffer(24, 8)
        drawText(
            buffer,
            TextParams("1 1", 8, Rgb(255, 255, 255), true, Rgb(0, 0, 255), Anchor.TOP_LEFT, 0, plateSpaces = false),
        )
        assertEquals(Rgb(0, 0, 255), buffer.get(0, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(8, 0))
        assertEquals(Rgb(0, 0, 255), buffer.get(16, 0))
    }

    @Test
    fun nonBreakingSpaceFollowsTheSpaceBackground() {
        val buffer = FrameBuffer(24, 8)
        drawText(
            buffer,
            TextParams("1\u00A01", 8, Rgb(255, 255, 255), true, Rgb(0, 0, 255), Anchor.TOP_LEFT, 0, plateSpaces = false),
        )
        assertEquals(Rgb(0, 0, 255), buffer.get(0, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(8, 0))
    }

    @Test
    fun spaceBackgroundFillsGapsWithoutAPlate() {
        val buffer = FrameBuffer(24, 8)
        drawText(
            buffer,
            TextParams("1 1", 8, Rgb(255, 255, 255), false, Rgb(0, 0, 255), Anchor.TOP_LEFT, 0, plateSpaces = true),
        )
        assertEquals(Rgb(255, 255, 255), buffer.get(3, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
        assertEquals(Rgb(0, 0, 255), buffer.get(8, 0))
    }

    @Test
    fun newlineStartsAnotherLine() {
        val buffer = FrameBuffer(16, 16)
        drawText(buffer, TextParams("1\n1", 8, Rgb(255, 255, 255), false, Rgb(0, 0, 0), Anchor.TOP_LEFT, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(3, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(3, 8))
        assertEquals(Rgb(0, 0, 0), buffer.get(8, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(8, 7))
    }

    @Test
    fun digitsTwoThroughNineAreNotSolidBlocks() {
        val solid = IntArray(8) { 0xFF }
        for (digit in '2'..'9') {
            assertFalse(glyphRows(digit).contentEquals(solid), "glyphe $digit")
        }
        val buffer = FrameBuffer(8, 8)
        drawText(buffer, TextParams("3", 8, Rgb(255, 255, 255), false, Rgb(0, 0, 0), Anchor.TOP_LEFT, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(2, 0))
    }
}
