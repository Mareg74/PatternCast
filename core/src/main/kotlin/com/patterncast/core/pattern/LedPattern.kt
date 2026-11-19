package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.color.roundHalfUp
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.text.glyphRows

fun integerScale(wallW: Int, wallH: Int, outW: Int, outH: Int): Int? {
    if (wallW <= 0 || wallH <= 0) return null
    val n = minOf(outW / wallW, outH / wallH)
    return if (n >= 1) n else null
}

fun sanitizeLed(previous: LedParams, incoming: LedParams): LedParams {
    fun side(next: Int, old: Int) = if (next in 1..4096) next else old
    fun count(next: Int, old: Int) = if (next in 1..256) next else old
    return incoming.copy(
        panelW = side(incoming.panelW, previous.panelW),
        panelH = side(incoming.panelH, previous.panelH),
        columns = count(incoming.columns, previous.columns),
        rows = count(incoming.rows, previous.rows),
    )
}

fun drawLed(buffer: FrameBuffer, params: LedParams) {
    buffer.fill(Rgb(0, 0, 0))
    val wallW = params.panelW * params.columns
    val wallH = params.panelH * params.rows
    if (wallW <= 0 || wallH <= 0) return
    if (params.panelW <= 0 || params.panelH <= 0) return
    val seam = params.seam.coerceBytes()
    when (params.placement) {
        LedPlacement.ONE_TO_ONE -> {
            // Clamp iteration to the intersection of the wall and the output buffer so that
            // a huge wall with an offset placing only a few pixels in-bounds does not visit
            // every wall pixel (avoids unbounded O(wall) work for a small output).
            val wxStart = maxOf(0, -params.offsetX)
            val wxEnd = minOf(wallW, buffer.width - params.offsetX)
            val wyStart = maxOf(0, -params.offsetY)
            val wyEnd = minOf(wallH, buffer.height - params.offsetY)
            for (wy in wyStart until wyEnd) {
                for (wx in wxStart until wxEnd) {
                    buffer.set(wx + params.offsetX, wy + params.offsetY, wallPixel(wx, wy, params, seam))
                }
            }
        }
        LedPlacement.INTEGER -> {
            val n = integerScale(wallW, wallH, buffer.width, buffer.height) ?: return
            for (wy in 0 until wallH) {
                for (wx in 0 until wallW) {
                    val color = wallPixel(wx, wy, params, seam)
                    val left = wx * n + params.offsetX
                    val top = wy * n + params.offsetY
                    for (dy in 0 until n) {
                        for (dx in 0 until n) {
                            buffer.set(left + dx, top + dy, color)
                        }
                    }
                }
            }
        }
        LedPlacement.FILL -> {
            for (y in 0 until buffer.height) {
                val wy = wallIndex(y, wallH, buffer.height)
                for (x in 0 until buffer.width) {
                    val wx = wallIndex(x, wallW, buffer.width)
                    buffer.set(x, y, wallPixel(wx, wy, params, seam))
                }
            }
        }
    }
}

private fun wallIndex(coord: Int, wall: Int, out: Int): Int {
    if (out == 1) return 0
    return roundHalfUp(coord.toDouble() * (wall - 1) / (out - 1))
}

private fun wallPixel(x: Int, y: Int, params: LedParams, seam: Rgb): Rgb {
    val onSeam = x % params.panelW == params.panelW - 1 || y % params.panelH == params.panelH - 1
    if (onSeam) return seam
    if (params.numbers && numberBit(x, y, params)) {
        return if (seam == Rgb(255, 255, 255)) Rgb(0, 0, 0) else Rgb(255, 255, 255)
    }
    return Rgb(0, 0, 0)
}

private fun numberBit(x: Int, y: Int, params: LedParams): Boolean {
    if (params.panelW < 12 || params.panelH < 12) return false
    val col = x / params.panelW
    val row = y / params.panelH
    if (col !in 0 until params.columns || row !in 0 until params.rows) return false
    val text = (row * params.columns + col + 1).toString()
    val textW = text.length * 8
    if (textW > params.panelW - 4 || 8 > params.panelH - 4) return false
    val localX = x - col * params.panelW - 2
    val localY = y - row * params.panelH - 2
    if (localX !in 0 until textW || localY !in 0 until 8) return false
    val bits = glyphRows(text[localX / 8])[localY]
    return (bits shr (7 - localX % 8)) and 1 == 1
}
