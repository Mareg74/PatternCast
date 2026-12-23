package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.frame.FrameBuffer

fun drawPattern(buffer: FrameBuffer, params: PatternParams, range: ColorRange, timeSeconds: Double) {
    when (params) {
        is GridParams -> drawGrid(buffer, params, timeSeconds)
        is LineParams -> drawLine(buffer, params, timeSeconds)
        is SolidParams -> drawSolid(buffer, params, range)
        is TextParams -> drawText(buffer, params)
        is BarsParams -> drawBars(buffer, params, range)
        is GrayParams -> drawGray(buffer, params, range)
        is CheckerParams -> drawChecker(buffer, params)
        is GeometryParams -> drawGeometry(buffer, params)
        is LedParams -> drawLed(buffer, params, timeSeconds)
        is OverscanParams -> drawOverscan(buffer, params)
        is SharpnessParams -> drawSharpness(buffer, params, range)
        is BoxParams -> drawBox(buffer, params, timeSeconds)
        is RatioParams -> drawRatio(buffer, params)
    }
}
