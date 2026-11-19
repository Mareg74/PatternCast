package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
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
        assertEquals(Rgb(255, 255, 255), origin.get(1, 0))
        assertEquals(Rgb(0, 0, 0), origin.get(2, 0))
        val shifted = FrameBuffer(12, 12)
        drawLed(shifted, led(LedPlacement.ONE_TO_ONE, 10, 10))
        assertEquals(Rgb(0, 0, 0), shifted.get(10, 10))
        assertEquals(Rgb(255, 255, 255), shifted.get(11, 10))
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
        val buffer = FrameBuffer(2, 2)
        drawLed(buffer, led(LedPlacement.FILL, 9, 9))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(1, 1))
    }

    @Test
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
