package com.patterncast.core.pattern

import com.patterncast.core.frame.FrameBuffer

fun drawChecker(buffer: FrameBuffer, params: CheckerParams) {
    val cell = params.cell.coerceAtLeast(1)
    val a = params.colorA.coerceBytes()
    val b = params.colorB.coerceBytes()
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            buffer.set(x, y, if ((x / cell + y / cell) % 2 == 0) a else b)
        }
    }
}