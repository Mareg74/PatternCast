package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.math.floor

fun drawGrid(buffer: FrameBuffer, params: GridParams, timeSeconds: Double) {
    val pitch = params.pitch.coerceAtLeast(1)
    val thickness = params.thickness.coerceAtLeast(1)
    val shift = if (params.scroll == Scroll.NONE) 0 else floor(timeSeconds * params.speedPxPerSecond).toInt()
    buffer.fill(params.background.coerceBytes())
    val ink = params.line.coerceBytes()
    if (params.scroll == Scroll.CROSS) {
        drawCross(buffer, thickness, shift, params.travel, ink)
    } else {
        if (thickness >= pitch) {
            buffer.fill(ink)
        } else {
            val (signX, signY) = gridSigns(params.scroll, params.shownTravel())
            paintAxis(buffer, signX * shift, pitch, thickness, vertical = true, ink)
            paintAxis(buffer, signY * shift, pitch, thickness, vertical = false, ink)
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

private fun gridSigns(scroll: Scroll, travel: Travel): Pair<Int, Int> = when (scroll) {
    Scroll.HORIZONTAL -> 1 to 0
    Scroll.VERTICAL -> 0 to 1
    Scroll.DIAGONAL_DOWN_RIGHT -> 1 to 1
    Scroll.DIAGONAL -> travelSigns(travel)
    else -> 0 to 0
}

private fun travelSigns(travel: Travel): Pair<Int, Int> = when (travel) {
    Travel.DOWN_RIGHT -> 1 to 1
    Travel.UP_RIGHT -> 1 to -1
    Travel.DOWN_LEFT -> -1 to 1
    Travel.UP_LEFT -> -1 to -1
}

private fun drawCross(buffer: FrameBuffer, thickness: Int, shift: Int, travel: Travel, ink: Rgb) {
    val (signX, signY) = travelSigns(travel)
    if (buffer.width <= 0 || buffer.height <= 0 || thickness <= 0) return
    paintWrapped(buffer, signX * shift, thickness, vertical = true, ink)
    paintWrapped(buffer, signY * shift, thickness, vertical = false, ink)
}

private fun paintAxis(
    buffer: FrameBuffer,
    origin: Int,
    pitch: Int,
    thickness: Int,
    vertical: Boolean,
    ink: Rgb,
) {
    val limit = if (vertical) buffer.width else buffer.height
    val span = if (vertical) buffer.height else buffer.width
    if (limit <= 0 || span <= 0 || pitch <= 0 || thickness <= 0) return
    for (band in 0 until thickness) {
        var position = positiveMod(origin + band, pitch)
        while (position < limit) {
            if (vertical) {
                for (y in 0 until span) buffer.set(position, y, ink)
            } else {
                for (x in 0 until span) buffer.set(x, position, ink)
            }
            position += pitch
        }
    }
}

private fun paintWrapped(buffer: FrameBuffer, origin: Int, thickness: Int, vertical: Boolean, ink: Rgb) {
    val limit = if (vertical) buffer.width else buffer.height
    val span = if (vertical) buffer.height else buffer.width
    if (limit <= 0 || span <= 0) return
    for (band in 0 until thickness) {
        val position = positiveMod(origin + band, limit)
        if (vertical) {
            for (y in 0 until span) buffer.set(position, y, ink)
        } else {
            for (x in 0 until span) buffer.set(x, position, ink)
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
