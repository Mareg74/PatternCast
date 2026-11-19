package com.patterncast.core.player

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.pattern.Direction
import com.patterncast.core.pattern.LineParams
import com.patterncast.core.pattern.SolidChoice
import com.patterncast.core.pattern.SolidParams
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
}
