package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class LinePatternTest {
    @Test
    fun verticalLineComesBackFromTheOtherSide() {
        val params = LineParams(Direction.VERTICAL, 1, 10.0, Rgb(255, 255, 255), Rgb(0, 0, 0))
        val later = FrameBuffer(4, 1)
        drawLine(later, params, 0.4)
        assertEquals(Rgb(255, 255, 255), later.get(0, 0))
        assertEquals(Rgb(0, 0, 0), later.get(1, 0))
    }

    @Test
    fun downRightDiagonalMovesOffTheOrigin() {
        val params = LineParams(Direction.DIAGONAL, 1, 10.0, Rgb(255, 255, 255), Rgb(0, 0, 0), Travel.DOWN_RIGHT)
        val start = FrameBuffer(4, 4)
        drawLine(start, params, 0.0)
        assertEquals(Rgb(255, 255, 255), start.get(0, 0))
        assertEquals(Rgb(0, 0, 0), start.get(1, 0))
        val later = FrameBuffer(4, 4)
        drawLine(later, params, 0.1)
        assertEquals(Rgb(255, 255, 255), later.get(1, 0))
        assertEquals(Rgb(0, 0, 0), later.get(0, 0))
    }
}
