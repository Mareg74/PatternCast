package com.patterncast.core.player

import com.patterncast.core.color.ColorRange
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.pattern.BoxParams
import com.patterncast.core.pattern.GridParams
import com.patterncast.core.pattern.LineParams
import com.patterncast.core.pattern.PatternParams
import com.patterncast.core.pattern.Scroll
import com.patterncast.core.pattern.drawPattern

class PatternPlayer {
    private var firstAnimated: Double? = null
    private var lastAnimated: Double? = null
    private var animatedRenders = 0

    val actualHz: Double
        get() {
            val start = firstAnimated ?: return 0.0
            val end = lastAnimated ?: return 0.0
            val seconds = end - start
            return if (seconds <= 0.0 || animatedRenders < 2) 0.0 else (animatedRenders - 1) / seconds
        }

    fun animated(params: PatternParams): Boolean = when (params) {
        is GridParams -> params.scroll != Scroll.NONE
        is LineParams, is BoxParams -> true
        else -> false
    }

    fun render(buffer: FrameBuffer, params: PatternParams, range: ColorRange, timeSeconds: Double) {
        drawPattern(buffer, params, range, timeSeconds)
        if (animated(params)) {
            if (firstAnimated == null) firstAnimated = timeSeconds
            lastAnimated = timeSeconds
            animatedRenders += 1
        }
    }
}
