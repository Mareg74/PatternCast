package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.text.LabelMask
import com.patterncast.core.text.PanelFont
import com.patterncast.core.text.PanelFonts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LedPatternTest {
    private fun led(placement: LedPlacement, ox: Int = 0, oy: Int = 0) =
        LedParams(2, 2, 1, 1, Rgb(255, 255, 255), false, placement, ox, oy)

    @Test
    fun oneToOneStartsAtOriginAndOffsetShiftsTen() {
        val origin = FrameBuffer(4, 4)
        drawLed(origin, led(LedPlacement.ONE_TO_ONE))
        assertEquals(Rgb(255, 255, 255), origin.get(0, 0))
        assertEquals(Rgb(255, 255, 255), origin.get(1, 0))
        assertEquals(Rgb(0, 0, 0), origin.get(2, 0))
        val shifted = FrameBuffer(12, 12)
        drawLed(shifted, led(LedPlacement.ONE_TO_ONE, 10, 10))
        assertEquals(Rgb(255, 255, 255), shifted.get(10, 10))
        assertEquals(Rgb(255, 255, 255), shifted.get(11, 10))
        assertEquals(Rgb(0, 0, 0), shifted.get(9, 10))
    }

    @Test
    fun seamsIncludeTopAndLeftAndGrowInward() {
        val thin = FrameBuffer(8, 8)
        drawLed(thin, LedParams(6, 6, 1, 1, Rgb(255, 255, 255), false, LedPlacement.ONE_TO_ONE, 0, 0))
        assertEquals(Rgb(255, 255, 255), thin.get(0, 3))
        assertEquals(Rgb(255, 255, 255), thin.get(3, 0))
        assertEquals(Rgb(255, 255, 255), thin.get(5, 3))
        assertEquals(Rgb(255, 255, 255), thin.get(3, 5))
        assertEquals(Rgb(0, 0, 0), thin.get(2, 2))
        val thick = FrameBuffer(8, 8)
        drawLed(thick, LedParams(6, 6, 1, 1, Rgb(255, 255, 255), false, LedPlacement.ONE_TO_ONE, 0, 0, 2))
        assertEquals(Rgb(255, 255, 255), thick.get(1, 3))
        assertEquals(Rgb(0, 0, 0), thick.get(2, 2))
        assertEquals(Rgb(255, 255, 255), thick.get(4, 3))
    }

    @Test
    fun integerScalePicksLargestFitAndRefusesOverflow() {
        assertEquals(2, integerScale(2, 2, 5, 5))
        assertNull(integerScale(6, 6, 5, 5))
        val refused = FrameBuffer(5, 5)
        drawLed(refused, LedParams(6, 6, 1, 1, Rgb(255, 255, 255), false, LedPlacement.INTEGER, 0, 0))
        assertEquals(Rgb(0, 0, 0), refused.get(0, 0))
    }

    @Test
    fun fillMapsCornersAndIgnoresOffset() {
        val buffer = FrameBuffer(3, 3)
        drawLed(buffer, LedParams(3, 3, 1, 1, Rgb(255, 255, 255), false, LedPlacement.FILL, 9, 9))
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(1, 1))
        assertEquals(Rgb(255, 255, 255), buffer.get(2, 2))
    }

    @Test
    fun horizontalLinesMoveAcrossAFixedWall() {
        val params = LedParams(
            panelW = 8, panelH = 8, columns = 1, rows = 1,
            seam = Rgb(255, 255, 255), numbers = false,
            placement = LedPlacement.ONE_TO_ONE, offsetX = 0, offsetY = 0,
            motion = Scroll.HORIZONTAL, speedPxPerSecond = 100.0,
            lineCount = 1, lineLayer = LedLineLayer.OVER, lineColor = Rgb(255, 0, 0), lineThickness = 1,
        )
        val buffer = FrameBuffer(16, 16)
        drawLed(buffer, params, 0.05)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 4))
        assertEquals(Rgb(255, 0, 0), buffer.get(5, 4))
        assertEquals(Rgb(0, 0, 0), buffer.get(4, 4))
        val inside = params.copy(lineLayer = LedLineLayer.INTERIOR)
        drawLed(buffer, inside, 0.0)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 4))
        assertEquals(Rgb(0, 0, 0), buffer.get(1, 4))
    }

    @Test
    fun diagonalIsOneSlantedLine() {
        val params = LedParams(
            panelW = 8, panelH = 8, columns = 1, rows = 1,
            seam = Rgb(255, 255, 255), numbers = false,
            placement = LedPlacement.ONE_TO_ONE, offsetX = 0, offsetY = 0,
            motion = Scroll.DIAGONAL, travel = Travel.DOWN_RIGHT, speedPxPerSecond = 100.0,
            lineCount = 1, lineLayer = LedLineLayer.OVER, lineColor = Rgb(255, 0, 0), lineThickness = 1,
        )
        val buffer = FrameBuffer(8, 8)
        drawLed(buffer, params, 0.03)
        assertEquals(Rgb(255, 0, 0), buffer.get(1, 2))
        assertEquals(Rgb(255, 0, 0), buffer.get(2, 1))
        assertEquals(Rgb(0, 0, 0), buffer.get(2, 2))
        assertEquals(Rgb(0, 0, 0), buffer.get(3, 4))
        assertEquals(Rgb(0, 0, 0), buffer.get(4, 3))
        drawLed(buffer, params, 0.04)
        assertEquals(Rgb(0, 0, 0), buffer.get(1, 2))
        assertEquals(Rgb(255, 0, 0), buffer.get(2, 2))
    }

    @Test
    fun manyDiagonalLinesLeaveNoWideGap() {
        val params = LedParams(
            panelW = 8, panelH = 8, columns = 1, rows = 1,
            seam = Rgb(255, 255, 255), numbers = false,
            placement = LedPlacement.ONE_TO_ONE, offsetX = 0, offsetY = 0,
            motion = Scroll.DIAGONAL, travel = Travel.DOWN_RIGHT, speedPxPerSecond = 0.0,
            lineCount = 4, lineLayer = LedLineLayer.OVER, lineColor = Rgb(255, 0, 0), lineThickness = 1,
        )
        val buffer = FrameBuffer(8, 8)
        drawLed(buffer, params, 0.0)
        val span = 15
        val painted = BooleanArray(span)
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                if (buffer.get(x, y) == Rgb(255, 0, 0)) painted[x + y] = true
            }
        }
        val at = (0 until span).filter { painted[it] }
        assertEquals(4, at.size)
        val distances = at.indices.map { index ->
            val from = at[index]
            val next = at[(index + 1) % at.size]
            if (next > from) next - from else next + span - from
        }
        assertEquals(1, distances.max() - distances.min())
    }

    @Test
    fun manyHorizontalLinesLeaveNoWideGap() {
        val width = 15
        val buffer = FrameBuffer(width, 8)
        drawLed(buffer, axisLines(Scroll.HORIZONTAL, width, 8), 0.0)
        val painted = BooleanArray(width) { x -> buffer.get(x, 4) == Rgb(255, 0, 0) }
        assertEquals(4, painted.count { it })
        assertEquals(1, spacingSpread(painted))
    }

    @Test
    fun manyVerticalLinesLeaveNoWideGap() {
        val height = 15
        val buffer = FrameBuffer(8, height)
        drawLed(buffer, axisLines(Scroll.VERTICAL, 8, height), 0.0)
        val painted = BooleanArray(height) { y -> buffer.get(4, y) == Rgb(255, 0, 0) }
        assertEquals(4, painted.count { it })
        assertEquals(1, spacingSpread(painted))
    }

    @Test
    fun crossUsesTheChosenLineCountOnBothAxes() {
        val buffer = FrameBuffer(15, 10)
        drawLed(buffer, axisLines(Scroll.CROSS, 15, 10), 0.0)
        val columns = BooleanArray(15) { x -> buffer.get(x, 3) == Rgb(255, 0, 0) }
        val rows = BooleanArray(10) { y -> buffer.get(1, y) == Rgb(255, 0, 0) }
        assertEquals(4, columns.count { it })
        assertEquals(4, rows.count { it })
        assertEquals(1, spacingSpread(columns))
        assertEquals(1, spacingSpread(rows))
    }

    private fun axisLines(motion: Scroll, panelW: Int, panelH: Int) = LedParams(
        panelW = panelW, panelH = panelH, columns = 1, rows = 1,
        seam = Rgb(255, 255, 255), numbers = false,
        placement = LedPlacement.ONE_TO_ONE, offsetX = 0, offsetY = 0,
        motion = motion, speedPxPerSecond = 0.0,
        lineCount = 4, lineLayer = LedLineLayer.OVER, lineColor = Rgb(255, 0, 0), lineThickness = 1,
    )

    private fun spacingSpread(painted: BooleanArray): Int {
        val at = painted.indices.filter { painted[it] }
        val distances = at.indices.map { index ->
            val from = at[index]
            val next = at[(index + 1) % at.size]
            if (next > from) next - from else next + painted.size - from
        }
        return distances.max() - distances.min()
    }

    @Test
    fun labelsAreColumnNumberThenRowLetter() {
        assertEquals("1", panelLabel(0, 0, 5, LedNumbering.SERIES))
        assertEquals("6", panelLabel(0, 1, 5, LedNumbering.SERIES))
        assertEquals("A1", panelLabel(0, 0, 5, LedNumbering.ALPHANUMERIC))
        assertEquals("B2", panelLabel(1, 1, 5, LedNumbering.ALPHANUMERIC))
        assertEquals("C3", panelLabel(2, 2, 5, LedNumbering.ALPHANUMERIC))
        assertEquals("AA1", panelLabel(26, 0, 5, LedNumbering.ALPHANUMERIC))
        assertEquals("", panelLabel(0, 0, 5, LedNumbering.OFF))
    }

    @Test
    fun numberStaysInsideAThickSeam() {
        val params = LedParams(
            panelW = 64, panelH = 64, columns = 2, rows = 2,
            seam = Rgb(0, 255, 255), numbers = true,
            placement = LedPlacement.ONE_TO_ONE, offsetX = 0, offsetY = 0,
            seamThickness = 6,
        )
        val buffer = FrameBuffer(128, 128)
        val previous = PanelFonts.current
        PanelFonts.current = object : PanelFont {
            override fun mask(text: String, boxW: Int, boxH: Int): LabelMask {
                if (boxW < 8 || boxH < 8) return LabelMask.EMPTY
                return LabelMask(8, 8, IntArray(64) { 255 })
            }
        }
        try {
            drawLed(buffer, params)
        } finally {
            PanelFonts.current = previous
        }
        assertEquals(Rgb(0, 255, 255), buffer.get(2, 16))
        assertEquals(Rgb(0, 0, 0), buffer.get(8, 20))
        assertEquals(Rgb(255, 255, 255), buffer.get(9, 9))
        assertEquals(Rgb(255, 255, 255), buffer.get(16, 16))
        assertEquals(Rgb(0, 0, 0), buffer.get(17, 9))
        assertEquals(Rgb(0, 0, 0), buffer.get(40, 40))
    }

    fun sanitizeKeepsPreviousOnBadSize() {
        val previous = led(LedPlacement.ONE_TO_ONE)
        val kept = sanitizeLed(previous, previous.copy(panelW = 0, columns = 999))
        assertEquals(2, kept.panelW)
        assertEquals(1, kept.columns)
    }

    @Test
    fun oneToOneLargeWallWithOffsetOnlyDrawsInBoundsPixels() {
        // Wall is 1000×1000 (1 M pixels); buffer is only 4×4.
        // Offset −998 places wall origin off-screen, leaving only a 2×2 visible strip.
        // The bounded loop must draw the correct pixels without visiting all 1 M wall pixels.
        val bigParams = LedParams(
            panelW = 1, panelH = 1, columns = 1000, rows = 1000,
            seam = Rgb(255, 255, 255), numbers = false,
            placement = LedPlacement.ONE_TO_ONE,
            offsetX = -998, offsetY = -998,
        )
        val buffer = FrameBuffer(4, 4)
        drawLed(buffer, bigParams)
        // wx=998,wy=998 → buffer(0,0): panelW=1 so every pixel is a seam pixel → seam color
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
        // buffer(2,2) is beyond the 2×2 visible wall area → stays at fill color (black)
        assertEquals(Rgb(0, 0, 0), buffer.get(2, 2))
    }
}
