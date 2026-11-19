package com.patterncast.core.pattern

import com.patterncast.core.color.roundHalfUp
import com.patterncast.core.frame.FrameBuffer

fun drawRatio(buffer: FrameBuffer, params: RatioParams) {
    buffer.fill(params.background.coerceBytes())
    val ratio = when (params.aspect) {
        Aspect.R4_3 -> 4.0 / 3.0
        Aspect.R16_9 -> 16.0 / 9.0
        Aspect.R21_9 -> 21.0 / 9.0
        Aspect.R1_1 -> 1.0
    }
    var rectW = buffer.width
    var rectH = roundHalfUp(buffer.width / ratio)
    if (rectH > buffer.height) {
        rectH = buffer.height
        rectW = roundHalfUp(buffer.height * ratio)
    }
    val left = (buffer.width - rectW) / 2
    val top = (buffer.height - rectH) / 2
    val ink = params.foreground.coerceBytes()
    for (x in left until left + rectW) {
        buffer.set(x, top, ink)
        buffer.set(x, top + rectH - 1, ink)
    }
    for (y in top until top + rectH) {
        buffer.set(left, y, ink)
        buffer.set(left + rectW - 1, y, ink)
    }
}