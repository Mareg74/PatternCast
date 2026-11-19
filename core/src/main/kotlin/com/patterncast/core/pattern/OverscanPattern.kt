package com.patterncast.core.pattern

import com.patterncast.core.color.roundHalfUp
import com.patterncast.core.frame.FrameBuffer

fun drawOverscan(buffer: FrameBuffer, params: OverscanParams) {
    buffer.fill(params.background.coerceBytes())
    val percent = params.percent.coerceIn(0, 100)
    val insetX = roundHalfUp(buffer.width * percent / 100.0)
    val insetY = roundHalfUp(buffer.height * percent / 100.0)
    val right = buffer.width - 1 - insetX
    val bottom = buffer.height - 1 - insetY
    if (insetX > right || insetY > bottom) return
    val ink = params.foreground.coerceBytes()
    for (x in insetX..right) {
        buffer.set(x, insetY, ink)
        buffer.set(x, bottom, ink)
    }
    for (y in insetY..bottom) {
        buffer.set(insetX, y, ink)
        buffer.set(right, y, ink)
    }
}