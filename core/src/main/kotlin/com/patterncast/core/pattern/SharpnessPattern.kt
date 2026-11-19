package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.color.mapLevel
import com.patterncast.core.frame.FrameBuffer

fun drawSharpness(buffer: FrameBuffer, params: SharpnessParams, range: ColorRange) {
    val white = mapLevel(255, range).let { Rgb(it, it, it) }
    val black = mapLevel(0, range).let { Rgb(it, it, it) }
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            val vertical = when (params.axis) {
                SharpnessAxis.VERTICAL -> true
                SharpnessAxis.HORIZONTAL -> false
                SharpnessAxis.SPLIT -> x < buffer.width / 2
            }
            val on = if (vertical) x % 2 == 0 else y % 2 == 0
            buffer.set(x, y, if (on) white else black)
        }
    }
}