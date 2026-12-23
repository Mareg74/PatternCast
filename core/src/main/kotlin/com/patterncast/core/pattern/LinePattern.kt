package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.math.floor

fun positiveMod(value: Int, modulo: Int): Int = ((value % modulo) + modulo) % modulo

fun drawLine(buffer: FrameBuffer, params: LineParams, timeSeconds: Double) {
    buffer.fill(params.background.coerceBytes())
    val origin = floor(timeSeconds * params.speedPxPerSecond).toInt()
    val ink = params.line.coerceBytes()
    val thickness = params.thickness
    if (thickness <= 0 || buffer.width <= 0 || buffer.height <= 0) return
    when (params.direction) {
        Direction.VERTICAL -> paintWrappedLine(buffer, origin, thickness, vertical = true, ink)
        Direction.HORIZONTAL -> paintWrappedLine(buffer, origin, thickness, vertical = false, ink)
        Direction.DIAGONAL_BACK, Direction.DIAGONAL_FORWARD, Direction.DIAGONAL ->
            paintDiagonal(buffer, origin, thickness, params, ink)
    }
}

private fun paintWrappedLine(buffer: FrameBuffer, origin: Int, thickness: Int, vertical: Boolean, ink: Rgb) {
    val limit = if (vertical) buffer.width else buffer.height
    val span = if (vertical) buffer.height else buffer.width
    for (band in 0 until thickness) {
        val position = positiveMod(origin + band, limit)
        if (vertical) {
            for (y in 0 until span) buffer.set(position, y, ink)
        } else {
            for (x in 0 until span) buffer.set(x, position, ink)
        }
    }
}

private fun paintDiagonal(buffer: FrameBuffer, origin: Int, thickness: Int, params: LineParams, ink: Rgb) {
    val travel = params.uiTravel()
    val sum = travel == Travel.DOWN_RIGHT || travel == Travel.UP_LEFT
    val sign = if (travel == Travel.DOWN_RIGHT || travel == Travel.UP_RIGHT) 1 else -1
    val span = buffer.width + buffer.height
    val shift = sign * origin
    for (y in 0 until buffer.height) {
        val low = if (sum) y else -y
        val high = if (sum) y + buffer.width else buffer.width - y
        for (band in 0 until thickness) {
            val along = congruent(shift + band, span, low, high) ?: continue
            val x = if (sum) along - y else along + y
            if (x in 0 until buffer.width) buffer.set(x, y, ink)
        }
    }
}

private fun congruent(remainder: Int, span: Int, low: Int, high: Int): Int? {
    if (span <= 0 || low >= high) return null
    var value = positiveMod(remainder, span)
    if (value < low) {
        val steps = (low - value + span - 1) / span
        value += steps * span
    }
    while (value - span >= low) value -= span
    return if (value < high) value else null
}
