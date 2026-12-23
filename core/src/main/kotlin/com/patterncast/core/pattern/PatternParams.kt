package com.patterncast.core.pattern

import com.patterncast.core.color.BLACK
import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.color.WHITE
import kotlinx.serialization.Serializable

@Serializable
enum class PatternId {
    GRID,
    LINE,
    SOLID,
    TEXT,
    BARS,
    GRAY,
    CHECKER,
    GEOMETRY,
    LED,
    OVERSCAN,
    SHARPNESS,
    BOX,
    RATIO,
}

@Serializable
enum class Scroll { NONE, HORIZONTAL, VERTICAL, DIAGONAL_DOWN_RIGHT, DIAGONAL, CROSS }

enum class Travel { DOWN_RIGHT, UP_RIGHT, DOWN_LEFT, UP_LEFT }

@Serializable
enum class Corners { HIDDEN, L, TICKS }

@Serializable
enum class Direction { VERTICAL, HORIZONTAL, DIAGONAL_BACK, DIAGONAL_FORWARD, DIAGONAL }

@Serializable
enum class SolidChoice { BLACK, WHITE, RED, GREEN, BLUE, CYAN, MAGENTA, YELLOW, CUSTOM }

@Serializable
enum class Anchor {
    TOP_LEFT,
    TOP_CENTER,
    TOP_RIGHT,
    MID_LEFT,
    CENTER,
    MID_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_CENTER,
    BOTTOM_RIGHT,
}

@Serializable
enum class BarLevel { FULL, SEVENTY_FIVE }

@Serializable
enum class GrayMode { RAMP, STEPS_8, STEPS_16, STEPS_32 }

@Serializable
enum class LedPlacement { ONE_TO_ONE, INTEGER, FILL }

@Serializable
enum class LedNumbering { SERIES, ALPHANUMERIC, OFF }

@Serializable
enum class LedLineLayer { OVER, INTERIOR }

@Serializable
enum class SharpnessAxis { VERTICAL, HORIZONTAL, SPLIT }

@Serializable
enum class Aspect { R4_3, R16_9, R21_9, R1_1 }

@Serializable
sealed interface PatternParams

@Serializable
data class GridParams(
    val pitch: Int,
    val thickness: Int,
    val line: Rgb,
    val background: Rgb,
    val scroll: Scroll,
    val speedPxPerSecond: Double,
    val corners: Corners,
    val motion: Scroll = Scroll.HORIZONTAL,
    val travel: Travel = Travel.DOWN_RIGHT,
) : PatternParams

@Serializable
data class LineParams(
    val direction: Direction,
    val thickness: Int,
    val speedPxPerSecond: Double,
    val line: Rgb,
    val background: Rgb,
    val travel: Travel = Travel.DOWN_RIGHT,
) : PatternParams

@Serializable
data class SolidParams(
    val choice: SolidChoice,
    val custom: Rgb,
) : PatternParams

@Serializable
data class TextParams(
    val text: String,
    val sizePx: Int,
    val foreground: Rgb,
    val plate: Boolean,
    val plateColor: Rgb,
    val anchor: Anchor,
    val marginPx: Int,
    val plateSpaces: Boolean = true,
) : PatternParams

@Serializable
data class BarsParams(
    val level: BarLevel,
) : PatternParams

@Serializable
data class GrayParams(
    val mode: GrayMode,
) : PatternParams

@Serializable
data class CheckerParams(
    val cell: Int,
    val colorA: Rgb,
    val colorB: Rgb,
    val colorsCustom: Boolean,
) : PatternParams

@Serializable
data class GeometryParams(
    val circle: Boolean,
    val cross: Boolean,
    val frame: Boolean,
    val corners: Boolean,
    val foreground: Rgb,
    val background: Rgb,
    val thickness: Int = 1,
) : PatternParams

@Serializable
data class LedParams(
    val panelW: Int,
    val panelH: Int,
    val columns: Int,
    val rows: Int,
    val seam: Rgb,
    val numbers: Boolean,
    val placement: LedPlacement,
    val offsetX: Int,
    val offsetY: Int,
    val seamThickness: Int = 1,
    val numbering: LedNumbering = LedNumbering.ALPHANUMERIC,
    val motion: Scroll = Scroll.NONE,
    val travel: Travel = Travel.DOWN_RIGHT,
    val speedPxPerSecond: Double = 50.0,
    val lineCount: Int = 1,
    val lineLayer: LedLineLayer = LedLineLayer.OVER,
    val lineColor: Rgb = WHITE,
    val lineThickness: Int = 1,
) : PatternParams

@Serializable
data class OverscanParams(
    val percent: Int,
    val foreground: Rgb,
    val background: Rgb,
) : PatternParams

@Serializable
data class SharpnessParams(
    val axis: SharpnessAxis,
) : PatternParams

@Serializable
data class BoxParams(
    val side: Int,
    val speedPxPerSecond: Double,
    val foreground: Rgb,
    val background: Rgb,
) : PatternParams

@Serializable
data class RatioParams(
    val aspect: Aspect,
    val foreground: Rgb,
    val background: Rgb,
) : PatternParams

fun defaultText(): TextParams = TextParams(
    "PATTERNCAST\nDEV BY MAREG74",
    48,
    Rgb(255, 0, 255),
    true,
    BLACK,
    Anchor.CENTER,
    32,
)

fun defaultParams(id: PatternId, width: Int, height: Int, range: ColorRange): PatternParams = when (id) {
    PatternId.GRID -> GridParams(32, 1, WHITE, BLACK, Scroll.NONE, 120.0, Corners.HIDDEN)
    PatternId.LINE -> LineParams(Direction.VERTICAL, 4, 240.0, WHITE, BLACK)
    PatternId.SOLID -> SolidParams(SolidChoice.WHITE, WHITE)
    PatternId.TEXT -> defaultText()
    PatternId.BARS -> BarsParams(BarLevel.FULL)
    PatternId.GRAY -> GrayParams(GrayMode.RAMP)
    PatternId.CHECKER -> CheckerParams(32, BLACK.map(range), WHITE.map(range), false)
    PatternId.GEOMETRY -> GeometryParams(true, true, true, true, WHITE, BLACK)
    PatternId.LED -> LedParams(192, 192, 8, 4, WHITE, true, LedPlacement.INTEGER, 0, 0)
    PatternId.OVERSCAN -> OverscanParams(5, WHITE, BLACK)
    PatternId.SHARPNESS -> SharpnessParams(SharpnessAxis.SPLIT)
    PatternId.BOX -> BoxParams(160, 400.0, WHITE, BLACK)
    PatternId.RATIO -> RatioParams(Aspect.R4_3, WHITE, BLACK)
}

fun Scroll.asMotion(): Scroll = when (this) {
    Scroll.DIAGONAL_DOWN_RIGHT -> Scroll.DIAGONAL
    Scroll.NONE -> Scroll.HORIZONTAL
    else -> this
}

fun GridParams.rememberedMotion(): Scroll {
    val source = if (scroll == Scroll.NONE) motion else scroll
    return source.asMotion()
}

fun GridParams.shownTravel(): Travel =
    if (scroll == Scroll.DIAGONAL_DOWN_RIGHT) Travel.DOWN_RIGHT else travel

fun GridParams.fixed(): GridParams = copy(scroll = Scroll.NONE, motion = rememberedMotion())

fun GridParams.animated(): GridParams {
    val next = rememberedMotion()
    return copy(scroll = next, motion = next, travel = shownTravel())
}

fun GridParams.withMotion(next: Scroll, nextTravel: Travel = shownTravel()): GridParams {
    val motion = next.asMotion()
    return copy(scroll = motion, motion = motion, travel = nextTravel)
}

fun LineParams.uiDirection(): Direction = when (direction) {
    Direction.DIAGONAL_BACK, Direction.DIAGONAL_FORWARD, Direction.DIAGONAL -> Direction.DIAGONAL
    else -> direction
}

fun LineParams.uiTravel(): Travel = when (direction) {
    Direction.DIAGONAL_BACK -> Travel.UP_RIGHT
    Direction.DIAGONAL_FORWARD -> Travel.DOWN_RIGHT
    else -> travel
}

fun LineParams.withTravel(next: Travel): LineParams = copy(direction = Direction.DIAGONAL, travel = next)
