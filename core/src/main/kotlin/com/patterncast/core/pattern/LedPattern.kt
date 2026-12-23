package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.color.roundHalfUp
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.text.LabelMask
import com.patterncast.core.text.PANEL_MARGIN
import com.patterncast.core.text.PanelFonts
import kotlin.math.floor

fun integerScale(wallW: Int, wallH: Int, outW: Int, outH: Int): Int? {
    if (wallW <= 0 || wallH <= 0) return null
    val n = minOf(outW / wallW, outH / wallH)
    return if (n >= 1) n else null
}

data class LedDisplay(val x: Int, val y: Int, val width: Int, val height: Int, val scale: Int)

fun ledDisplay(params: LedParams, outW: Int, outH: Int): LedDisplay {
    val wallW = params.panelW * params.columns
    val wallH = params.panelH * params.rows
    if (params.placement == LedPlacement.FILL || wallW <= 0 || wallH <= 0) {
        return LedDisplay(0, 0, outW, outH, 1)
    }
    val scale = if (params.placement == LedPlacement.INTEGER) {
        integerScale(wallW, wallH, outW, outH) ?: 1
    } else {
        1
    }
    return LedDisplay(params.offsetX, params.offsetY, wallW * scale, wallH * scale, scale)
}

fun sanitizeLed(previous: LedParams, incoming: LedParams): LedParams {
    fun side(next: Int, old: Int) = if (next in 1..4096) next else old
    fun count(next: Int, old: Int) = if (next in 1..256) next else old
    return incoming.copy(
        panelW = side(incoming.panelW, previous.panelW),
        panelH = side(incoming.panelH, previous.panelH),
        columns = count(incoming.columns, previous.columns),
        rows = count(incoming.rows, previous.rows),
        seamThickness = if (incoming.seamThickness in 1..128) incoming.seamThickness else previous.seamThickness,
        lineCount = if (incoming.lineCount in 1..128) incoming.lineCount else previous.lineCount,
        lineThickness = if (incoming.lineThickness in 1..128) incoming.lineThickness else previous.lineThickness,
    )
}

private object WallBase {
    var signature: Int = 0
    var pixels: IntArray = IntArray(0)
}

fun drawLed(buffer: FrameBuffer, params: LedParams, timeSeconds: Double = 0.0) {
    buffer.fill(Rgb(0, 0, 0))
    val wallW = params.panelW * params.columns
    val wallH = params.panelH * params.rows
    if (wallW <= 0 || wallH <= 0) return
    if (params.panelW <= 0 || params.panelH <= 0) return
    val seam = params.seam.coerceBytes()
    val ink = params.lineColor.coerceBytes()
    val labels = panelLabels(params)
    val base = wallBase(params, wallW, wallH, seam, ink, labels)
    val moving = params.motion != Scroll.NONE
    val shift = if (moving) floor(timeSeconds * params.speedPxPerSecond).toInt() else 0
    val scale = if (params.placement == LedPlacement.INTEGER) {
        integerScale(wallW, wallH, buffer.width, buffer.height) ?: return
    } else {
        1
    }
    when (params.placement) {
        LedPlacement.FILL -> blitFill(buffer, base, wallW, wallH, params, seam, ink, labels, shift)
        else -> blitWall(buffer, base, wallW, wallH, params.offsetX, params.offsetY, scale)
    }
    if (moving && params.placement != LedPlacement.FILL) {
        stampLines(buffer, params, wallW, wallH, seam, pack(ink), labels, shift, scale)
    }
}

private fun wallBase(
    params: LedParams,
    wallW: Int,
    wallH: Int,
    seam: Rgb,
    ink: Rgb,
    labels: Array<LabelMask>?,
): IntArray {
    var signature = params.panelW
    signature = 31 * signature + params.panelH
    signature = 31 * signature + params.columns
    signature = 31 * signature + params.rows
    signature = 31 * signature + seam.r
    signature = 31 * signature + seam.g
    signature = 31 * signature + seam.b
    signature = 31 * signature + params.seamThickness
    signature = 31 * signature + params.numbering.ordinal
    signature = 31 * signature + if (params.numbers) System.identityHashCode(PanelFonts.current) else 0
    if (signature == WallBase.signature && WallBase.pixels.size == wallW * wallH) return WallBase.pixels
    val built = IntArray(wallW * wallH)
    for (y in 0 until wallH) {
        val row = y * wallW
        for (x in 0 until wallW) {
            built[row + x] = pack(wallPixel(x, y, params, seam, ink, labels, wallW, wallH, 0, false))
        }
    }
    WallBase.signature = signature
    WallBase.pixels = built
    return built
}

private fun blitWall(
    buffer: FrameBuffer,
    base: IntArray,
    wallW: Int,
    wallH: Int,
    offsetX: Int,
    offsetY: Int,
    scale: Int,
) {
    if (scale == 1) {
        val yStart = maxOf(0, -offsetY)
        val yEnd = minOf(wallH, buffer.height - offsetY)
        val xStart = maxOf(0, -offsetX)
        val xEnd = minOf(wallW, buffer.width - offsetX)
        val width = xEnd - xStart
        if (width <= 0) return
        for (wy in yStart until yEnd) {
            buffer.blitSpan(xStart + offsetX, wy + offsetY, base, wy * wallW + xStart, width)
        }
        return
    }
    for (wy in 0 until wallH) {
        val row = wy * wallW
        for (wx in 0 until wallW) {
            val color = base[row + wx]
            val left = wx * scale + offsetX
            val top = wy * scale + offsetY
            for (dy in 0 until scale) {
                for (dx in 0 until scale) buffer.setPacked(left + dx, top + dy, color)
            }
        }
    }
}

private class FillFrame(
    val signature: Int,
    val width: Int,
    val height: Int,
    val pixels: IntArray,
    val xStart: IntArray,
    val xEnd: IntArray,
    val yStart: IntArray,
    val yEnd: IntArray,
)

private var fillFrame: FillFrame? = null

private fun blitFill(
    buffer: FrameBuffer,
    base: IntArray,
    wallW: Int,
    wallH: Int,
    params: LedParams,
    seam: Rgb,
    ink: Rgb,
    labels: Array<LabelMask>?,
    shift: Int,
) {
    val frame = fillFrame(buffer.width, buffer.height, base, wallW, wallH)
    for (y in 0 until buffer.height) {
        buffer.blitSpan(0, y, frame.pixels, y * buffer.width, buffer.width)
    }
    if (params.motion == Scroll.NONE) return
    val packedInk = pack(ink)
    val over = params.lineLayer == LedLineLayer.OVER
    visitLines(params, wallW, wallH, shift) { wx, wy ->
        if (!over && blocksLine(wx, wy, params, seam, labels)) return@visitLines
        val x0 = frame.xStart[wx]
        val y0 = frame.yStart[wy]
        if (x0 < 0 || y0 < 0) return@visitLines
        for (y in y0 until frame.yEnd[wy]) {
            for (x in x0 until frame.xEnd[wx]) buffer.setPacked(x, y, packedInk)
        }
    }
}

private fun fillFrame(width: Int, height: Int, base: IntArray, wallW: Int, wallH: Int): FillFrame {
    val cached = fillFrame
    val signature = WallBase.signature
    if (cached != null && cached.signature == signature && cached.width == width && cached.height == height) {
        return cached
    }
    val mapX = IntArray(width) { wallIndex(it, wallW, width) }
    val mapY = IntArray(height) { wallIndex(it, wallH, height) }
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        val source = mapY[y] * wallW
        val dest = y * width
        for (x in 0 until width) pixels[dest + x] = base[source + mapX[x]]
    }
    val (xStart, xEnd) = outputRanges(mapX, wallW)
    val (yStart, yEnd) = outputRanges(mapY, wallH)
    return FillFrame(signature, width, height, pixels, xStart, xEnd, yStart, yEnd).also { fillFrame = it }
}

private fun outputRanges(map: IntArray, wall: Int): Pair<IntArray, IntArray> {
    val start = IntArray(wall) { -1 }
    val end = IntArray(wall)
    for (output in map.indices) {
        val at = map[output]
        if (at !in 0 until wall) continue
        if (start[at] < 0) start[at] = output
        end[at] = output + 1
    }
    return start to end
}

private fun stampLines(
    buffer: FrameBuffer,
    params: LedParams,
    wallW: Int,
    wallH: Int,
    seam: Rgb,
    packedInk: Int,
    labels: Array<LabelMask>?,
    shift: Int,
    scale: Int,
) {
    val over = params.lineLayer == LedLineLayer.OVER
    visitLines(params, wallW, wallH, shift) { wx, wy ->
        if (!over && blocksLine(wx, wy, params, seam, labels)) return@visitLines
        val left = wx * scale + params.offsetX
        val top = wy * scale + params.offsetY
        for (dy in 0 until scale) {
            for (dx in 0 until scale) buffer.setPacked(left + dx, top + dy, packedInk)
        }
    }
}

private fun visitLines(
    params: LedParams,
    wallW: Int,
    wallH: Int,
    shift: Int,
    block: (Int, Int) -> Unit,
) {
    val thick = params.lineThickness.coerceIn(1, 128)
    val count = params.lineCount.coerceIn(1, 128)
    val (signX, signY) = ledMotionSigns(params.motion, params.travel)
    if (params.motion == Scroll.DIAGONAL || params.motion == Scroll.DIAGONAL_DOWN_RIGHT) {
        visitDiagonal(wallW, wallH, count, thick, shift, signX, signY, block)
        return
    }
    val vertical = params.motion != Scroll.VERTICAL
    val horizontal = params.motion == Scroll.VERTICAL || params.motion == Scroll.CROSS
    if (vertical) eachLineCoord(wallW, count, thick, shift, signX) { x ->
        for (y in 0 until wallH) block(x, y)
    }
    if (horizontal) eachLineCoord(wallH, count, thick, shift, signY) { y ->
        for (x in 0 until wallW) block(x, y)
    }
}

private fun visitDiagonal(
    wallW: Int,
    wallH: Int,
    count: Int,
    thick: Int,
    shift: Int,
    signX: Int,
    signY: Int,
    block: (Int, Int) -> Unit,
) {
    val span = wallW + wallH - 1
    if (span <= 0 || count <= 0 || thick <= 0 || signX == 0 || signY == 0) return
    val lines = minOf(count, span)
    val minPhase = diagonalMinPhase(wallW, wallH, signX, signY)
    val origin = positiveMod(shift, span)
    for (slot in 0 until lines) {
        val start = slotStart(slot, span, lines)
        val width = slotStart(slot + 1, span, lines) - start
        val paint = minOf(thick, width)
        for (band in 0 until paint) {
            val phase = positiveMod(origin + start + band, span) + minPhase
            for (x in 0 until wallW) {
                val y = signY * (phase - signX * x)
                if (y in 0 until wallH) block(x, y)
            }
        }
    }
}

private fun slotStart(slot: Int, span: Int, lines: Int): Int = (slot.toLong() * span / lines).toInt()

private fun phaseSlot(local: Int, span: Int, lines: Int): Int {
    var slot = ((local.toLong() * lines) / span).toInt()
    if (slot < 0) slot = 0
    if (slot >= lines) slot = lines - 1
    while (slot < lines - 1 && slotStart(slot + 1, span, lines) <= local) slot++
    while (slot > 0 && slotStart(slot, span, lines) > local) slot--
    return slot
}

private fun diagonalMinPhase(wallW: Int, wallH: Int, signX: Int, signY: Int): Int =
    (if (signX > 0) 0 else signX * (wallW - 1)) + (if (signY > 0) 0 else signY * (wallH - 1))

private fun onDiagonal(
    x: Int,
    y: Int,
    wallW: Int,
    wallH: Int,
    count: Int,
    thick: Int,
    shift: Int,
    signX: Int,
    signY: Int,
): Boolean {
    val span = wallW + wallH - 1
    if (span <= 0 || count <= 0 || thick <= 0 || signX == 0 || signY == 0) return false
    val lines = minOf(count, span)
    val normalized = signX * x + signY * y - diagonalMinPhase(wallW, wallH, signX, signY)
    val local = positiveMod(normalized - shift, span)
    val slot = phaseSlot(local, span, lines)
    val start = slotStart(slot, span, lines)
    val width = slotStart(slot + 1, span, lines) - start
    return local - start < minOf(thick, width)
}

private fun eachLineCoord(span: Int, count: Int, thick: Int, shift: Int, sign: Int, block: (Int) -> Unit) {
    if (span <= 0 || count <= 0 || thick <= 0 || sign == 0) return
    val lines = minOf(count, span)
    val origin = positiveMod(sign * shift, span)
    for (slot in 0 until lines) {
        val start = slotStart(slot, span, lines)
        val width = slotStart(slot + 1, span, lines) - start
        val paint = minOf(thick, width)
        for (band in 0 until paint) block(positiveMod(origin + start + band, span))
    }
}

private fun blocksLine(x: Int, y: Int, params: LedParams, seam: Rgb, labels: Array<LabelMask>?): Boolean {
    val thick = params.seamThickness.coerceIn(1, 128)
    val localX = x % params.panelW
    val localY = y % params.panelH
    if (localX < thick || localY < thick || localX >= params.panelW - thick || localY >= params.panelH - thick) return true
    if (labels == null) return false
    val col = x / params.panelW
    val row = y / params.panelH
    if (col !in 0 until params.columns || row !in 0 until params.rows) return false
    return labels[row * params.columns + col].at(localX - thick - PANEL_MARGIN, localY - thick - PANEL_MARGIN) > 0
}

private fun pack(rgb: Rgb): Int {
    val color = rgb.coerceBytes()
    return (0xFF shl 24) or (color.r shl 16) or (color.g shl 8) or color.b
}

private fun ledMotionSigns(motion: Scroll, travel: Travel): Pair<Int, Int> = when (motion) {
    Scroll.VERTICAL -> 0 to 1
    Scroll.DIAGONAL, Scroll.DIAGONAL_DOWN_RIGHT, Scroll.CROSS -> when (travel) {
        Travel.DOWN_RIGHT -> 1 to 1
        Travel.UP_RIGHT -> 1 to -1
        Travel.DOWN_LEFT -> -1 to 1
        Travel.UP_LEFT -> -1 to -1
    }
    else -> 1 to 0
}

private fun wallIndex(coord: Int, wall: Int, out: Int): Int {
    if (out == 1) return 0
    return roundHalfUp(coord.toDouble() * (wall - 1) / (out - 1))
}

private fun panelLabels(params: LedParams): Array<LabelMask>? {
    if (!params.numbers || params.numbering == LedNumbering.OFF) return null
    val inset = params.seamThickness.coerceIn(1, 128) + PANEL_MARGIN
    val boxW = params.panelW - 2 * inset
    val boxH = params.panelH - 2 * inset
    if (boxW < 8 || boxH < 8) return null
    val font = PanelFonts.current
    return Array(params.columns * params.rows) { index ->
        val column = index % params.columns
        val row = index / params.columns
        font.mask(panelLabel(column, row, params.columns, params.numbering), boxW, boxH)
    }
}

private fun ledLineAt(x: Int, y: Int, params: LedParams, wallW: Int, wallH: Int, shift: Int): Boolean {
    if (params.motion == Scroll.NONE) return false
    val thick = params.lineThickness.coerceIn(1, 128)
    val count = params.lineCount.coerceIn(1, 128)
    val (signX, signY) = ledMotionSigns(params.motion, params.travel)
    return when (params.motion) {
        Scroll.VERTICAL -> repeatedLine(y, wallH, count, thick, shift, signY)
        Scroll.DIAGONAL, Scroll.DIAGONAL_DOWN_RIGHT ->
            onDiagonal(x, y, wallW, wallH, count, thick, shift, signX, signY)
        Scroll.CROSS -> repeatedLine(x, wallW, count, thick, shift, signX) || repeatedLine(y, wallH, count, thick, shift, signY)
        else -> repeatedLine(x, wallW, count, thick, shift, signX)
    }
}

private fun repeatedLine(coord: Int, span: Int, count: Int, thick: Int, shift: Int, sign: Int): Boolean {
    if (span <= 0 || count <= 0 || thick <= 0 || sign == 0) return false
    val lines = minOf(count, span)
    val local = positiveMod(coord - sign * shift, span)
    val slot = phaseSlot(local, span, lines)
    val start = slotStart(slot, span, lines)
    val width = slotStart(slot + 1, span, lines) - start
    return local - start < minOf(thick, width)
}

private fun wallPixel(
    x: Int,
    y: Int,
    params: LedParams,
    seam: Rgb,
    ink: Rgb,
    labels: Array<LabelMask>?,
    wallW: Int,
    wallH: Int,
    shift: Int,
    drawLines: Boolean,
): Rgb {
    val onLine = drawLines && ledLineAt(x, y, params, wallW, wallH, shift)
    if (params.lineLayer == LedLineLayer.OVER && onLine) return ink
    val thick = params.seamThickness.coerceIn(1, 128)
    val localX = x % params.panelW
    val localY = y % params.panelH
    val onSeam = localX < thick || localY < thick ||
        localX >= params.panelW - thick || localY >= params.panelH - thick
    if (onSeam) return seam
    if (labels != null) {
        val col = x / params.panelW
        val row = y / params.panelH
        if (col in 0 until params.columns && row in 0 until params.rows) {
            val cover = labels[row * params.columns + col].at(localX - thick - PANEL_MARGIN, localY - thick - PANEL_MARGIN)
            if (cover > 0) return Rgb(cover, cover, cover)
        }
    }
    if (onLine) return ink
    return Rgb(0, 0, 0)
}

internal fun panelLabel(column: Int, row: Int, columns: Int, numbering: LedNumbering): String = when (numbering) {
    LedNumbering.SERIES -> (row * columns + column + 1).toString()
    LedNumbering.ALPHANUMERIC -> "${rowLetters(column)}${row + 1}"
    LedNumbering.OFF -> ""
}

internal fun rowLetters(index: Int): String {
    var value = index
    val letters = StringBuilder()
    do {
        letters.append('A' + (value % 26))
        value = value / 26 - 1
    } while (value >= 0)
    return letters.reverse().toString()
}
