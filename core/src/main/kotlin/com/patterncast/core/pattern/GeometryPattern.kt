package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

fun drawGeometry(buffer: FrameBuffer, params: GeometryParams) {
    buffer.fill(params.background.coerceBytes())
    val ink = params.foreground.coerceBytes()
    val width = buffer.width
    val height = buffer.height
    val thick = params.thickness.coerceIn(1, 128)
    if (params.frame) drawFrame(buffer, thick, ink)
    if (params.cross) drawCross(buffer, thick, ink)
    if (params.circle) drawCircle(buffer, thick, ink)
    if (params.corners) drawCorners(buffer, thick, ink)
}

private fun drawFrame(buffer: FrameBuffer, thick: Int, ink: Rgb) {
    val width = buffer.width
    val height = buffer.height
    for (t in 0 until thick) {
        if (t < height) {
            for (x in 0 until width) {
                buffer.set(x, t, ink)
                buffer.set(x, height - 1 - t, ink)
            }
        }
        if (t < width) {
            for (y in 0 until height) {
                buffer.set(t, y, ink)
                buffer.set(width - 1 - t, y, ink)
            }
        }
    }
}

private fun drawCross(buffer: FrameBuffer, thick: Int, ink: Rgb) {
    val width = buffer.width
    val height = buffer.height
    if (width <= 0 || height <= 0) return
    // Thickness 1 already covers every pixel that touches the center. Each extra
    // pixel of thickness adds one pixel on both sides, so an even frame stays balanced.
    val extra = thick - 1
    val yTop = (height - 1) / 2 - extra
    val yBottom = height / 2 + extra
    val xLeft = (width - 1) / 2 - extra
    val xRight = width / 2 + extra
    for (y in yTop..yBottom) {
        for (x in 0 until width) buffer.set(x, y, ink)
    }
    for (x in xLeft..xRight) {
        for (y in 0 until height) buffer.set(x, y, ink)
    }
}

private fun drawCircle(buffer: FrameBuffer, thick: Int, ink: Rgb) {
    val width = buffer.width
    val height = buffer.height
    val radius = floor(minOf(width, height) / 2.0) - 1
    if (radius < 0) return
    val limit = thick - 0.5
    for (y in 0 until height) {
        for (x in 0 until width) {
            val distance = hypot(x + 0.5 - width / 2.0, y + 0.5 - height / 2.0)
            if (abs(distance - radius) <= limit) buffer.set(x, y, ink)
        }
    }
}

private fun drawCorners(buffer: FrameBuffer, thick: Int, ink: Rgb) {
    val width = buffer.width
    val height = buffer.height
    val arm = 64
    for (i in 0 until arm) {
        for (t in 0 until thick) {
            buffer.set(i, t, ink)
            buffer.set(t, i, ink)
            buffer.set(width - 1 - i, t, ink)
            buffer.set(width - 1 - t, i, ink)
            buffer.set(i, height - 1 - t, ink)
            buffer.set(t, height - 1 - i, ink)
            buffer.set(width - 1 - i, height - 1 - t, ink)
            buffer.set(width - 1 - t, height - 1 - i, ink)
        }
    }
}