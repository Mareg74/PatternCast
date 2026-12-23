package com.patterncast.core.player

import com.patterncast.core.color.ColorRange
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.pattern.BoxParams
import com.patterncast.core.pattern.GridParams
import com.patterncast.core.pattern.LedParams
import com.patterncast.core.pattern.LineParams
import com.patterncast.core.pattern.PatternParams
import com.patterncast.core.pattern.Scroll
import com.patterncast.core.pattern.TextParams
import com.patterncast.core.pattern.drawPattern
import com.patterncast.core.pattern.drawText
import com.patterncast.core.pattern.ledDisplay

class PatternPlayer {
    private val samples = ArrayDeque<Double>()

    val actualHz: Double
        get() {
            if (samples.size < 2) return 0.0
            val seconds = samples.last() - samples.first()
            return if (seconds <= 0.0) 0.0 else (samples.size - 1) / seconds
        }

    fun animated(params: PatternParams): Boolean = when (params) {
        is GridParams -> params.scroll != Scroll.NONE
        is LedParams -> params.motion != Scroll.NONE && params.speedPxPerSecond != 0.0
        is LineParams, is BoxParams -> true
        else -> false
    }

    fun render(
        buffer: FrameBuffer,
        params: PatternParams,
        range: ColorRange,
        timeSeconds: Double,
        text: TextParams? = null,
    ) {
        drawPattern(buffer, params, range, timeSeconds)
        if (text != null) {
            val display = (params as? LedParams)?.let { ledDisplay(it, buffer.width, buffer.height) }
            if (display == null) {
                drawText(buffer, text)
            } else {
                drawText(buffer, text, display.x, display.y, display.width, display.height)
            }
        }
        if (animated(params)) {
            samples.addLast(timeSeconds)
            val cutoff = timeSeconds - 1.0
            while (samples.size > 2 && samples.first() < cutoff) samples.removeFirst()
        } else {
            samples.clear()
        }
    }
}
