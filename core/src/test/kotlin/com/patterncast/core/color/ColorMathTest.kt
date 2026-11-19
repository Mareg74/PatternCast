package com.patterncast.core.color

import kotlin.test.Test
import kotlin.test.assertEquals

class ColorMathTest {
    @Test
    fun fullRangeKeepsEndpoints() {
        assertEquals(0, mapLevel(0, ColorRange.FULL))
        assertEquals(255, mapLevel(255, ColorRange.FULL))
    }

    @Test
    fun limitedRangeUsesSpecFormula() {
        assertEquals(16, mapLevel(0, ColorRange.LIMITED))
        assertEquals(235, mapLevel(255, ColorRange.LIMITED))
        assertEquals(180, mapLevel(191, ColorRange.LIMITED))
    }

    @Test
    fun halfRoundsAwayFromZeroOnThePositiveSide() {
        assertEquals(128, roundHalfUp(127.5))
    }

    @Test
    fun levelsOutsideByteAreClampedBeforeMapping() {
        assertEquals(255, mapLevel(300, ColorRange.FULL))
        assertEquals(16, mapLevel(-4, ColorRange.LIMITED))
    }
}
