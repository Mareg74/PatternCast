package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.frame.FrameBuffer

fun drawPattern(buffer: FrameBuffer, params: PatternParams, range: ColorRange, timeSeconds: Double) {
    when (params) {
        is SolidParams -> drawSolid(buffer, params, range)
        is BarsParams -> drawBars(buffer, params, range)
        is GrayParams -> drawGray(buffer, params, range)
        is SharpnessParams -> drawSharpness(buffer, params, range)
        is GridParams -> drawGrid(buffer, params, timeSeconds)
        is LineParams -> drawLine(buffer, params, timeSeconds)
        is CheckerParams -> drawChecker(buffer, params)
        is GeometryParams -> drawGeometry(buffer, params)
        is OverscanParams -> drawOverscan(buffer, params)
        is RatioParams -> drawRatio(buffer, params)
        is TextParams -> drawText(buffer, params)
        is BoxParams -> drawBox(buffer, params, timeSeconds)
        else -> Unit
    }
}
