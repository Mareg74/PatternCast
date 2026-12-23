package com.patterncast.core.player

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.pattern.Direction
import com.patterncast.core.pattern.LineParams
import com.patterncast.core.pattern.Anchor
import com.patterncast.core.pattern.LedParams
import com.patterncast.core.pattern.LedPlacement
import com.patterncast.core.pattern.SolidChoice
import com.patterncast.core.pattern.SolidParams
import com.patterncast.core.pattern.TextParams
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PatternPlayerTest {
    @Test
    fun lineAtALaterTimeMatchesTheClock() {
        val player = PatternPlayer()
        val buffer = FrameBuffer(4, 1)
        val params = LineParams(Direction.VERTICAL, 1, 10.0, Rgb(255, 255, 255), Rgb(0, 0, 0))
        player.render(buffer, params, ColorRange.FULL, 0.4)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
        assertTrue(player.animated(params))
        assertFalse(player.animated(SolidParams(SolidChoice.WHITE, Rgb(0, 0, 0))))
    }

    @Test
    fun textSitsOnTopOfThePattern() {
        val player = PatternPlayer()
        val buffer = FrameBuffer(8, 8)
        val pattern = SolidParams(SolidChoice.RED, Rgb(0, 0, 0))
        val text = TextParams("1", 8, Rgb(255, 255, 255), false, Rgb(0, 0, 0), Anchor.TOP_LEFT, 0)
        player.render(buffer, pattern, ColorRange.FULL, 0.0, text)
        assertEquals(Rgb(255, 255, 255), buffer.get(3, 0))
        assertEquals(Rgb(255, 0, 0), buffer.get(0, 0))
    }

    @Test
    fun textCentersOnTheScaledLedWall() {
        val player = PatternPlayer()
        val buffer = FrameBuffer(20, 12)
        val led = LedParams(
            panelW = 4,
            panelH = 2,
            columns = 1,
            rows = 1,
            seam = Rgb(0, 0, 0),
            numbers = false,
            placement = LedPlacement.INTEGER,
            offsetX = 0,
            offsetY = 0,
        )
        val text = TextParams("1", 8, Rgb(255, 255, 255), false, Rgb(0, 0, 0), Anchor.CENTER, 0)
        player.render(buffer, led, ColorRange.FULL, 0.0, text)
        assertEquals(Rgb(255, 255, 255), buffer.get(9, 1))
        assertEquals(Rgb(0, 0, 0), buffer.get(9, 0))
    }
}
