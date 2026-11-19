package com.patterncast.core.color

import kotlin.math.floor
import kotlinx.serialization.Serializable

@Serializable
enum class ColorRange { FULL, LIMITED }

fun roundHalfUp(value: Double): Int = floor(value + 0.5).toInt()

fun mapLevel(v: Int, range: ColorRange): Int {
    val clamped = v.coerceIn(0, 255)
    if (range == ColorRange.FULL) return clamped
    return 16 + roundHalfUp(clamped / 255.0 * 219.0)
}

@Serializable
data class Rgb(val r: Int, val g: Int, val b: Int) {
    fun coerceBytes(): Rgb = Rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
    fun map(range: ColorRange): Rgb = Rgb(mapLevel(r, range), mapLevel(g, range), mapLevel(b, range))
}

val BLACK = Rgb(0, 0, 0)
val WHITE = Rgb(255, 255, 255)
