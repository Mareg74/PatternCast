package com.patterncast.core.pattern

import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.text.glyphRows
import kotlin.math.max

fun drawText(buffer: FrameBuffer, params: TextParams) {
    val scale = max(1, params.sizePx / 8)
    val advance = 8 * scale
    val blockW = params.text.length * advance
    val blockH = 8 * scale
    val originX = when (params.anchor) {
        Anchor.TOP_LEFT, Anchor.MID_LEFT, Anchor.BOTTOM_LEFT -> params.marginPx
        Anchor.TOP_RIGHT, Anchor.MID_RIGHT, Anchor.BOTTOM_RIGHT -> buffer.width - blockW - params.marginPx
        Anchor.TOP_CENTER, Anchor.CENTER, Anchor.BOTTOM_CENTER -> (buffer.width - blockW) / 2
    }
    val originY = when (params.anchor) {
        Anchor.TOP_LEFT, Anchor.TOP_CENTER, Anchor.TOP_RIGHT -> params.marginPx
        Anchor.BOTTOM_LEFT, Anchor.BOTTOM_CENTER, Anchor.BOTTOM_RIGHT -> buffer.height - blockH - params.marginPx
        Anchor.MID_LEFT, Anchor.CENTER, Anchor.MID_RIGHT -> (buffer.height - blockH) / 2
    }
    val ink = params.foreground.coerceBytes()
    if (params.plate) {
        val plate = params.plateColor.coerceBytes()
        for (y in originY until originY + blockH) {
            for (x in originX until originX + blockW) {
                buffer.set(x, y, plate)
            }
        }
    }
    params.text.forEachIndexed { index, char ->
        val glyphX = originX + index * advance
        val rows = glyphRows(char)
        for (row in 0 until 8) {
            val bits = rows[row]
            for (col in 0 until 8) {
                if ((bits shr (7 - col)) and 1 == 0) continue
                val px = glyphX + col * scale
                val py = originY + row * scale
                for (dy in 0 until scale) {
                    for (dx in 0 until scale) {
                        buffer.set(px + dx, py + dy, ink)
                    }
                }
            }
        }
    }
}
