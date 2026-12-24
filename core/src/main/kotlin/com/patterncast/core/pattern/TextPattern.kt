package com.patterncast.core.pattern

import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.text.glyphRows
import kotlin.math.max

fun drawText(
    buffer: FrameBuffer,
    params: TextParams,
    frameX: Int = 0,
    frameY: Int = 0,
    frameW: Int = buffer.width,
    frameH: Int = buffer.height,
) {
    val scale = max(1, params.sizePx / 8)
    val advance = 8 * scale
    val lineH = 8 * scale
    val lines = params.text.split("\r\n", "\n", "\r")
    val blockH = lines.size * lineH
    val originY = frameY + when (params.anchor) {
        Anchor.TOP_LEFT, Anchor.TOP_CENTER, Anchor.TOP_RIGHT -> params.marginPx
        Anchor.BOTTOM_LEFT, Anchor.BOTTOM_CENTER, Anchor.BOTTOM_RIGHT -> frameH - blockH - params.marginPx
        Anchor.MID_LEFT, Anchor.CENTER, Anchor.MID_RIGHT -> (frameH - blockH) / 2
    }
    val ink = params.foreground.coerceBytes()
    val plate = params.plateColor.coerceBytes()
    lines.forEachIndexed { lineIndex, line ->
        val lineW = line.length * advance
        val originX = frameX + when (params.anchor) {
            Anchor.TOP_LEFT, Anchor.MID_LEFT, Anchor.BOTTOM_LEFT -> params.marginPx
            Anchor.TOP_RIGHT, Anchor.MID_RIGHT, Anchor.BOTTOM_RIGHT -> frameW - lineW - params.marginPx
            Anchor.TOP_CENTER, Anchor.CENTER, Anchor.BOTTOM_CENTER -> (frameW - lineW) / 2
        }
        val top = originY + lineIndex * lineH
        line.forEachIndexed { index, char ->
            val glyphX = originX + index * advance
            val fill = if (Character.isSpaceChar(char)) params.plateSpaces else params.plate
            if (fill) {
                for (y in top until top + lineH) {
                    for (x in glyphX until glyphX + advance) buffer.set(x, y, plate)
                }
            }
            val rows = glyphRows(char)
            for (row in 0 until 8) {
                val bits = rows[row]
                for (col in 0 until 8) {
                    if ((bits shr (7 - col)) and 1 == 0) continue
                    val px = glyphX + col * scale
                    val py = top + row * scale
                    for (dy in 0 until scale) {
                        for (dx in 0 until scale) buffer.set(px + dx, py + dy, ink)
                    }
                }
            }
        }
    }
}
