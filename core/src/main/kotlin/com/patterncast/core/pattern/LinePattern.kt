package com.patterncast.core.pattern

import com.patterncast.core.frame.FrameBuffer
import kotlin.math.floor

fun positiveMod(value: Int, modulo: Int): Int = ((value % modulo) + modulo) % modulo

fun drawLine(buffer: FrameBuffer, params: LineParams, timeSeconds: Double) {
    buffer.fill(params.background.coerceBytes())
    val origin = floor(timeSeconds * params.speedPxPerSecond).toInt()
    val ink = params.line.coerceBytes()
    val span = buffer.width + buffer.height
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            val on = when (params.direction) {
                Direction.VERTICAL -> positiveMod(x - origin, buffer.width) < params.thickness
                Direction.HORIZONTAL -> positiveMod(y - origin, buffer.height) < params.thickness
                Direction.DIAGONAL_BACK -> positiveMod(x - y - origin, span) < params.thickness
                Direction.DIAGONAL_FORWARD -> positiveMod(x + y - origin, span) < params.thickness
            }
            if (on) buffer.set(x, y, ink)
        }
    }
}
