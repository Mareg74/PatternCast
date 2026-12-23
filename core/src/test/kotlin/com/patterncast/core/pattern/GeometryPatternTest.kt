package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class GeometryPatternTest {
    @Test
    fun frameUsesOuterPixels() {
        val buffer = FrameBuffer(5, 5)
        drawGeometry(buffer, GeometryParams(false, false, true, false, Rgb(255, 255, 255), Rgb(0, 0, 0)))
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 2))
        assertEquals(Rgb(255, 255, 255), buffer.get(4, 2))
        assertEquals(Rgb(0, 0, 0), buffer.get(2, 2))
    }

    @Test
    fun crossIsBalancedOnAnEvenHdmiFrame() {
        val buffer = FrameBuffer(1920, 1080)
        drawGeometry(buffer, GeometryParams(false, true, false, false, Rgb(255, 0, 0), Rgb(0, 0, 0)))
        assertEquals(Rgb(255, 0, 0), buffer.get(959, 0))
        assertEquals(Rgb(255, 0, 0), buffer.get(960, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(958, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(961, 0))
        assertEquals(Rgb(255, 0, 0), buffer.get(0, 539))
        assertEquals(Rgb(255, 0, 0), buffer.get(0, 540))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 538))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 541))
    }

    @Test
    fun crossUsesTheMiddlePixelWhenTheSizeIsOdd() {
        val buffer = FrameBuffer(5, 5)
        drawGeometry(buffer, GeometryParams(false, true, false, false, Rgb(255, 0, 0), Rgb(0, 0, 0)))
        assertEquals(Rgb(255, 0, 0), buffer.get(2, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(1, 0))
        assertEquals(Rgb(255, 0, 0), buffer.get(0, 2))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 1))
    }

    @Test
    fun circleStaysCenteredInAnEvenFrame() {
        val width = 8
        val height = 6
        val buffer = FrameBuffer(width, height)
        drawGeometry(buffer, GeometryParams(true, false, false, false, Rgb(255, 255, 255), Rgb(0, 0, 0)))
        var minX = width
        var maxX = 0
        var minY = height
        var maxY = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (buffer.get(x, y) != Rgb(255, 255, 255)) continue
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
        assertEquals(width - 1, minX + maxX)
        assertEquals(height - 1, minY + maxY)
    }

    @Test
    fun frameGrowsInwardFromTheOuterPixel() {
        val buffer = FrameBuffer(8, 8)
        drawGeometry(buffer, geometry(frame = true, thickness = 3))
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 4))
        assertEquals(Rgb(255, 255, 255), buffer.get(2, 4))
        assertEquals(Rgb(0, 0, 0), buffer.get(3, 4))
        assertEquals(Rgb(255, 255, 255), buffer.get(4, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(4, 2))
        assertEquals(Rgb(0, 0, 0), buffer.get(4, 3))
    }

    @Test
    fun crossAddsOnePixelOnEachSide() {
        val even = FrameBuffer(1920, 1080)
        drawGeometry(even, geometry(cross = true, thickness = 2, foreground = Rgb(255, 0, 0)))
        assertEquals(Rgb(255, 0, 0), even.get(958, 0))
        assertEquals(Rgb(255, 0, 0), even.get(961, 0))
        assertEquals(Rgb(0, 0, 0), even.get(957, 0))
        assertEquals(Rgb(0, 0, 0), even.get(962, 0))
        assertEquals(Rgb(255, 0, 0), even.get(0, 538))
        assertEquals(Rgb(255, 0, 0), even.get(0, 541))
        assertEquals(Rgb(0, 0, 0), even.get(0, 537))
        assertEquals(Rgb(0, 0, 0), even.get(0, 542))

        val odd = FrameBuffer(5, 5)
        drawGeometry(odd, geometry(cross = true, thickness = 2, foreground = Rgb(255, 0, 0)))
        assertEquals(Rgb(255, 0, 0), odd.get(1, 0))
        assertEquals(Rgb(255, 0, 0), odd.get(3, 0))
        assertEquals(Rgb(0, 0, 0), odd.get(0, 0))
        assertEquals(Rgb(0, 0, 0), odd.get(4, 0))
    }

    @Test
    fun circleThickensWithoutLeavingTheCenter() {
        val width = 48
        val height = 32
        val thin = FrameBuffer(width, height)
        val thick = FrameBuffer(width, height)
        drawGeometry(thin, geometry(circle = true, thickness = 1))
        drawGeometry(thick, geometry(circle = true, thickness = 3))
        var thinCount = 0
        var thickCount = 0
        var minX = width
        var maxX = 0
        var minY = height
        var maxY = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val wasThin = thin.get(x, y) == Rgb(255, 255, 255)
                val isThick = thick.get(x, y) == Rgb(255, 255, 255)
                if (wasThin) {
                    thinCount++
                    assertEquals(Rgb(255, 255, 255), thick.get(x, y))
                }
                if (!isThick) continue
                thickCount++
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
        assertEquals(true, thickCount > thinCount)
        assertEquals(width - 1, minX + maxX)
        assertEquals(height - 1, minY + maxY)
    }

    @Test
    fun cornersGrowInwardAlongTheSameArm() {
        val buffer = FrameBuffer(200, 200)
        drawGeometry(buffer, geometry(corners = true, thickness = 3))
        assertEquals(Rgb(255, 255, 255), buffer.get(10, 2))
        assertEquals(Rgb(0, 0, 0), buffer.get(10, 3))
        assertEquals(Rgb(255, 255, 255), buffer.get(63, 2))
        assertEquals(Rgb(0, 0, 0), buffer.get(64, 2))
        assertEquals(Rgb(255, 255, 255), buffer.get(2, 63))
        assertEquals(Rgb(0, 0, 0), buffer.get(3, 10))
    }

    private fun geometry(
        circle: Boolean = false,
        cross: Boolean = false,
        frame: Boolean = false,
        corners: Boolean = false,
        thickness: Int = 1,
        foreground: Rgb = Rgb(255, 255, 255),
    ) = GeometryParams(circle, cross, frame, corners, foreground, Rgb(0, 0, 0), thickness)
}