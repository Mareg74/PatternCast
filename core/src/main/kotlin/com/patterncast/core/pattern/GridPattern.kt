package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.math.floor

fun drawGrid(buffer: FrameBuffer, params: GridParams, timeSeconds: Double) {
    fun mod(value: Int, modulo: Int) = ((value % modulo) + modulo) % modulo
    val pitch = params.pitch.coerceAtLeast(1)
    val thickness = params.thickness.coerceAtLeast(1)
    val shift = if (params.scroll == Scroll.NONE) 0 else floor(timeSeconds * params.speedPxPerSecond).toInt()
    val shiftX = if (params.scroll == Scroll.HORIZONTAL || params.scroll == Scroll.DIAGONAL_DOWN_RIGHT) shift else 0
    val shiftY = if (params.scroll == Scroll.VERTICAL || params.scroll == Scroll.DIAGONAL_DOWN_RIGHT) shift else 0
    buffer.fill(params.background.coerceBytes())
    val ink = params.line.coerceBytes()
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            if (mod(x - shiftX, pitch) < thickness || mod(y - shiftY, pitch) < thickness) buffer.set(x, y, ink)
        }
    }
    when (params.corners) {
        Corners.HIDDEN -> Unit
        Corners.L -> drawCornerBrackets(buffer, 64, thickness, ink)
        Corners.TICKS -> {
            drawCornerBrackets(buffer, 32, thickness, ink)
            drawEdgeCenterMarks(buffer, 32, thickness, ink)
        }
    }
}

private fun drawCornerBrackets(buffer: FrameBuffer, arm: Int, thickness: Int, ink: Rgb) {
    val width = buffer.width
    val height = buffer.height
    for (i in 0 until arm) {
        for (t in 0 until thickness) {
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

private fun drawEdgeCenterMarks(buffer: FrameBuffer, length: Int, thickness: Int, ink: Rgb) {
    val width = buffer.width
    val height = buffer.height
    val x0 = (width - length) / 2
    val y0 = (height - length) / 2
    for (i in 0 until length) {
        for (t in 0 until thickness) {
            buffer.set(x0 + i, t, ink)
            buffer.set(x0 + i, height - 1 - t, ink)
            buffer.set(t, y0 + i, ink)
            buffer.set(width - 1 - t, y0 + i, ink)
        }
    }
}
