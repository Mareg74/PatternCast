package com.patterncast.core.pattern

import com.patterncast.core.frame.FrameBuffer

fun bounce(distance: Double, limit: Int, size: Int): Int {
    val span = (limit - size).coerceAtLeast(0)
    if (span == 0) return 0
    val period = span * 2.0
    val mod = ((distance % period) + period) % period
    return if (mod <= span) mod.toInt() else (period - mod).toInt()
}

fun drawBox(buffer: FrameBuffer, params: BoxParams, timeSeconds: Double) {
    buffer.fill(params.background.coerceBytes())
    val maxSide = minOf(buffer.width, buffer.height)
    val side = params.side.coerceIn(1, maxSide)
    val ink = params.foreground.coerceBytes()
    val distance = timeSeconds * params.speedPxPerSecond
    val x0 = bounce(distance, buffer.width, side)
    val y0 = bounce(distance, buffer.height, side)
    for (y in y0 until y0 + side) {
        for (x in x0 until x0 + side) {
            buffer.set(x, y, ink)
        }
    }
}