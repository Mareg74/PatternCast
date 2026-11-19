package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer

fun drawBars(buffer: FrameBuffer, params: BarsParams, range: ColorRange) {
    val peak = if (params.level == BarLevel.FULL) 255 else 191
    val colors = listOf(
        Rgb(peak, peak, peak), Rgb(peak, peak, 0), Rgb(0, peak, peak), Rgb(0, peak, 0),
        Rgb(peak, 0, peak), Rgb(peak, 0, 0), Rgb(0, 0, peak), Rgb(0, 0, 0),
    ).map { it.map(range) }
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            buffer.set(x, y, colors[minOf(7, x * 8 / buffer.width)])
        }
    }
}