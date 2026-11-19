package com.patterncast.core.pattern

import com.patterncast.core.frame.FrameBuffer
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

fun drawGeometry(buffer: FrameBuffer, params: GeometryParams) {
    buffer.fill(params.background.coerceBytes())
    val ink = params.foreground.coerceBytes()
    val width = buffer.width
    val height = buffer.height
    if (params.frame) {
        for (x in 0 until width) {
            buffer.set(x, 0, ink)
            buffer.set(x, height - 1, ink)
        }
        for (y in 0 until height) {
            buffer.set(0, y, ink)
            buffer.set(width - 1, y, ink)
        }
    }
    if (params.cross) {
        for (x in 0 until width) buffer.set(x, height / 2, ink)
        for (y in 0 until height) buffer.set(width / 2, y, ink)
    }
    if (params.circle) {
        val radius = floor(minOf(width, height) / 2.0) - 1
        if (radius >= 0) {
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val distance = hypot(x + 0.5 - width / 2.0, y + 0.5 - height / 2.0)
                    if (abs(distance - radius) <= 0.5) buffer.set(x, y, ink)
                }
            }
        }
    }
    if (params.corners) {
        val arm = 64
        for (i in 0 until arm) {
            buffer.set(i, 0, ink)
            buffer.set(0, i, ink)
            buffer.set(width - 1 - i, 0, ink)
            buffer.set(width - 1, i, ink)
            buffer.set(i, height - 1, ink)
            buffer.set(0, height - 1 - i, ink)
            buffer.set(width - 1 - i, height - 1, ink)
            buffer.set(width - 1, height - 1 - i, ink)
        }
    }
}