package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.color.mapLevel
import com.patterncast.core.color.roundHalfUp
import com.patterncast.core.frame.FrameBuffer

fun drawGray(buffer: FrameBuffer, params: GrayParams, range: ColorRange) {
    val steps = when (params.mode) {
        GrayMode.RAMP -> 0
        GrayMode.STEPS_8 -> 8
        GrayMode.STEPS_16 -> 16
        GrayMode.STEPS_32 -> 32
    }
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            val level = when {
                params.mode == GrayMode.RAMP && buffer.width == 1 -> 0
                params.mode == GrayMode.RAMP -> roundHalfUp(x / (buffer.width - 1).toDouble() * 255)
                else -> {
                    val i = minOf(steps - 1, x * steps / buffer.width)
                    roundHalfUp(i / (steps - 1).toDouble() * 255)
                }
            }
            val mapped = mapLevel(level, range)
            buffer.set(x, y, Rgb(mapped, mapped, mapped))
        }
    }
}