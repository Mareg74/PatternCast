package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer

fun drawSolid(buffer: FrameBuffer, params: SolidParams, range: ColorRange) {
    val source = when (params.choice) {
        SolidChoice.BLACK -> Rgb(0, 0, 0)
        SolidChoice.WHITE -> Rgb(255, 255, 255)
        SolidChoice.RED -> Rgb(255, 0, 0)
        SolidChoice.GREEN -> Rgb(0, 255, 0)
        SolidChoice.BLUE -> Rgb(0, 0, 255)
        SolidChoice.CYAN -> Rgb(0, 255, 255)
        SolidChoice.MAGENTA -> Rgb(255, 0, 255)
        SolidChoice.YELLOW -> Rgb(255, 255, 0)
        SolidChoice.CUSTOM -> params.custom.coerceBytes()
    }
    buffer.fill(source.map(range))
}
