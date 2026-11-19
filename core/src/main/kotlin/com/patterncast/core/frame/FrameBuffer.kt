package com.patterncast.core.frame

import com.patterncast.core.color.Rgb

class FrameBuffer(val width: Int, val height: Int) {
    private val pixels = Array(width * height) { Rgb(0, 0, 0) }

    fun get(x: Int, y: Int): Rgb = pixels[y * width + x]

    fun set(x: Int, y: Int, rgb: Rgb) {
        if (x < 0 || y < 0 || x >= width || y >= height) return
        pixels[y * width + x] = rgb
    }

    fun fill(rgb: Rgb) {
        for (i in pixels.indices) pixels[i] = rgb
    }
}
