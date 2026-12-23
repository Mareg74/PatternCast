package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class GridPatternTest {
    @Test
    fun linesSitOnPitch() {
        val buffer = FrameBuffer(8, 8)
        drawGrid(buffer, GridParams(4, 1, Rgb(255, 255, 255), Rgb(0, 0, 0), Scroll.NONE, 120.0, Corners.HIDDEN), 0.0)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 3))
        assertEquals(Rgb(0, 0, 0), buffer.get(1, 1))
    }

    @Test
    fun horizontalScrollMovesWithTime() {
        val params = GridParams(4, 1, Rgb(255, 0, 0), Rgb(0, 0, 0), Scroll.HORIZONTAL, 1.0, Corners.HIDDEN)
        val buffer = FrameBuffer(4, 1)
        drawGrid(buffer, params, 1.0)
        assertEquals(Rgb(255, 0, 0), buffer.get(1, 0))
    }

    @Test
    fun verticalAndDiagonalScrollShiftTheOpenAxis() {
        val vertical = FrameBuffer(4, 4)
        drawGrid(vertical, GridParams(4, 1, Rgb(255, 0, 0), Rgb(0, 0, 0), Scroll.VERTICAL, 1.0, Corners.HIDDEN), 1.0)
        assertEquals(Rgb(255, 0, 0), vertical.get(1, 1))
        assertEquals(Rgb(0, 0, 0), vertical.get(1, 0))

        val diagonal = FrameBuffer(4, 4)
        drawGrid(diagonal, GridParams(4, 1, Rgb(255, 0, 0), Rgb(0, 0, 0), Scroll.DIAGONAL_DOWN_RIGHT, 1.0, Corners.HIDDEN), 1.0)
        assertEquals(Rgb(255, 0, 0), diagonal.get(1, 2))
        assertEquals(Rgb(0, 0, 0), diagonal.get(0, 0))
    }

    @Test
    fun noneScrollIgnoresTime() {
        val buffer = FrameBuffer(8, 8)
        drawGrid(buffer, GridParams(4, 1, Rgb(255, 255, 255), Rgb(0, 0, 0), Scroll.NONE, 1.0, Corners.HIDDEN), 1.0)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 1))
        assertEquals(Rgb(0, 0, 0), buffer.get(1, 1))
    }

    @Test
    fun colorsStayAsGivenBytes() {
        val buffer = FrameBuffer(8, 8)
        drawPattern(
            buffer,
            GridParams(4, 1, Rgb(300, -1, 10), Rgb(-5, 400, 1), Scroll.NONE, 120.0, Corners.HIDDEN),
            ColorRange.LIMITED,
            0.0,
        )
        assertEquals(Rgb(255, 0, 10), buffer.get(0, 3))
        assertEquals(Rgb(0, 255, 1), buffer.get(1, 1))
    }

    @Test
    fun cornerLsAre64PxWithStrokeThickness() {
        val buffer = FrameBuffer(200, 200)
        drawGrid(buffer, GridParams(1000, 2, Rgb(255, 255, 255), Rgb(0, 0, 0), Scroll.NONE, 120.0, Corners.L), 0.0)
        assertEquals(Rgb(255, 255, 255), buffer.get(63, 199))
        assertEquals(Rgb(255, 255, 255), buffer.get(63, 198))
        assertEquals(Rgb(0, 0, 0), buffer.get(64, 199))
        assertEquals(Rgb(0, 0, 0), buffer.get(63, 197))
        assertEquals(Rgb(255, 255, 255), buffer.get(199, 63))
        assertEquals(Rgb(255, 255, 255), buffer.get(198, 63))
        assertEquals(Rgb(0, 0, 0), buffer.get(199, 64))
        assertEquals(Rgb(0, 0, 0), buffer.get(100, 199))
    }

    @Test
    fun ticksAre32PxAtCornersAndEdgeCenters() {
        val buffer = FrameBuffer(200, 200)
        drawGrid(buffer, GridParams(1000, 1, Rgb(255, 255, 255), Rgb(0, 0, 0), Scroll.NONE, 120.0, Corners.TICKS), 0.0)
        assertEquals(Rgb(255, 255, 255), buffer.get(31, 199))
        assertEquals(Rgb(0, 0, 0), buffer.get(32, 199))
        assertEquals(Rgb(255, 255, 255), buffer.get(84, 199))
        assertEquals(Rgb(255, 255, 255), buffer.get(115, 199))
        assertEquals(Rgb(0, 0, 0), buffer.get(83, 199))
        assertEquals(Rgb(0, 0, 0), buffer.get(116, 199))
        assertEquals(Rgb(255, 255, 255), buffer.get(168, 199))
        assertEquals(Rgb(0, 0, 0), buffer.get(167, 199))
        assertEquals(Rgb(255, 255, 255), buffer.get(199, 31))
        assertEquals(Rgb(0, 0, 0), buffer.get(199, 32))
        assertEquals(Rgb(255, 255, 255), buffer.get(199, 84))
        assertEquals(Rgb(255, 255, 255), buffer.get(199, 115))
        assertEquals(Rgb(0, 0, 0), buffer.get(199, 83))
        assertEquals(Rgb(0, 0, 0), buffer.get(199, 116))
    }

    @Test
    fun crossDrawsOneVerticalAndOneHorizontalLine() {
        val buffer = FrameBuffer(8, 8)
        drawGrid(
            buffer,
            GridParams(4, 1, Rgb(255, 255, 255), Rgb(0, 0, 0), Scroll.CROSS, 1.0, Corners.HIDDEN, Scroll.CROSS, Travel.DOWN_RIGHT),
            1.0,
        )
        assertEquals(Rgb(255, 255, 255), buffer.get(1, 3))
        assertEquals(Rgb(255, 255, 255), buffer.get(3, 1))
        assertEquals(Rgb(0, 0, 0), buffer.get(5, 3))
        assertEquals(Rgb(0, 0, 0), buffer.get(3, 5))
    }

    @Test
    fun upRightDiagonalMovesTheHorizontalLineUp() {
        val buffer = FrameBuffer(4, 4)
        drawGrid(
            buffer,
            GridParams(4, 1, Rgb(255, 0, 0), Rgb(0, 0, 0), Scroll.DIAGONAL, 1.0, Corners.HIDDEN, Scroll.DIAGONAL, Travel.UP_RIGHT),
            1.0,
        )
        assertEquals(Rgb(255, 0, 0), buffer.get(1, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
        assertEquals(Rgb(255, 0, 0), buffer.get(0, 3))
    }
}
