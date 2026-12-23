package com.patterncast.core.frame

import com.patterncast.core.color.Rgb

class FrameBuffer(val width: Int, val height: Int) {
    private val pixels = IntArray(width * height)

    fun get(x: Int, y: Int): Rgb {
        val packed = pixels[y * width + x]
        return Rgb((packed shr 16) and 0xFF, (packed shr 8) and 0xFF, packed and 0xFF)
    }

    fun set(x: Int, y: Int, rgb: Rgb) {
        if (x < 0 || y < 0 || x >= width || y >= height) return
        pixels[y * width + x] = pack(rgb.coerceBytes())
    }

    fun fill(rgb: Rgb) {
        pixels.fill(pack(rgb.coerceBytes()))
    }

    fun copyArgb(destination: IntArray) {
        System.arraycopy(pixels, 0, destination, 0, pixels.size)
    }

    fun setPacked(x: Int, y: Int, packed: Int) {
        if (x < 0 || y < 0 || x >= width || y >= height) return
        pixels[y * width + x] = packed
    }

    fun blitSpan(destX: Int, destY: Int, source: IntArray, sourceIndex: Int, length: Int) {
        if (destY !in 0 until height || length <= 0) return
        var sourceAt = sourceIndex
        var destAt = destX
        var count = length
        if (destAt < 0) {
            sourceAt -= destAt
            count += destAt
            destAt = 0
        }
        if (destAt + count > width) count = width - destAt
        if (count <= 0 || sourceAt < 0 || sourceAt + count > source.size) return
        System.arraycopy(source, sourceAt, pixels, destY * width + destAt, count)
    }

    private fun pack(rgb: Rgb): Int = (0xFF shl 24) or (rgb.r shl 16) or (rgb.g shl 8) or rgb.b
}
