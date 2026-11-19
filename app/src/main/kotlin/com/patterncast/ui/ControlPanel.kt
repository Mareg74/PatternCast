package com.patterncast.ui

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patterncast.app.R
import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.display.KnownDisplay
import com.patterncast.core.pattern.Anchor
import com.patterncast.core.pattern.Aspect
import com.patterncast.core.pattern.BarLevel
import com.patterncast.core.pattern.BarsParams
import com.patterncast.core.pattern.BoxParams
import com.patterncast.core.pattern.CheckerParams
import com.patterncast.core.pattern.Corners
import com.patterncast.core.pattern.Direction
import com.patterncast.core.pattern.GeometryParams
import com.patterncast.core.pattern.GrayMode
import com.patterncast.core.pattern.GrayParams
import com.patterncast.core.pattern.GridParams
import com.patterncast.core.pattern.LedParams
import com.patterncast.core.pattern.LedPlacement
import com.patterncast.core.pattern.LineParams
import com.patterncast.core.pattern.OverscanParams
import com.patterncast.core.pattern.PatternId
import com.patterncast.core.pattern.PatternParams
import com.patterncast.core.pattern.RatioParams
import com.patterncast.core.pattern.Scroll
import com.patterncast.core.pattern.SharpnessAxis
import com.patterncast.core.pattern.SharpnessParams
import com.patterncast.core.pattern.SolidChoice
import com.patterncast.core.pattern.SolidParams
import com.patterncast.core.pattern.TextParams
import com.patterncast.core.pattern.integerScale
import com.patterncast.core.session.Preset
import com.patterncast.core.session.Session
import com.patterncast.core.session.VideoMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class PanelState(
    val session: Session,
    val presets: List<Preset>,
    val modes: List<VideoMode>,
    val obtained: VideoMode,
    val noOutput: Boolean,
    val waiting: Boolean,
    val externals: List<KnownDisplay>,
    val desktopOn: Boolean,
    val desktopMessage: String,
    val saveMessage: String,
    val allocationFailed: Boolean,
    val presetName: String,
    val outputWidth: Int,
    val outputHeight: Int,
)

interface PanelActions {
    fun selectPattern(id: PatternId)
    fun replaceParams(params: PatternParams)
    fun setRange(range: ColorRange)
    fun setLed(params: LedParams)
    fun setPreview(enabled: Boolean)
    fun setBottom(enabled: Boolean)
    fun setDesktop(enabled: Boolean)
    fun requestMode(mode: VideoMode)
    fun setPresetName(name: String)
    fun savePreset()
    fun recallPreset()
    fun deletePreset()
    fun chooseExternal(id: Int)
}

fun patternNameRes(id: PatternId): Int = when (id) {
    PatternId.GRID -> R.string.pattern_grid
    PatternId.LINE -> R.string.pattern_line
    PatternId.SOLID -> R.string.pattern_solid
    PatternId.TEXT -> R.string.pattern_text
    PatternId.BARS -> R.string.pattern_bars
    PatternId.GRAY -> R.string.pattern_gray
    PatternId.CHECKER -> R.string.pattern_checker
    PatternId.GEOMETRY -> R.string.pattern_geometry
    PatternId.LED -> R.string.pattern_led
    PatternId.OVERSCAN -> R.string.pattern_overscan
    PatternId.SHARPNESS -> R.string.pattern_sharpness
    PatternId.BOX -> R.string.pattern_box
    PatternId.RATIO -> R.string.pattern_ratio
}

private val patternOrder = listOf(
    PatternId.GRID,
    PatternId.LINE,
    PatternId.SOLID,
    PatternId.TEXT,
    PatternId.BARS,
    PatternId.GRAY,
    PatternId.CHECKER,
    PatternId.GEOMETRY,
    PatternId.LED,
    PatternId.OVERSCAN,
    PatternId.SHARPNESS,
    PatternId.BOX,
    PatternId.RATIO,
)

fun formatMode(mode: VideoMode, actualHz: Double): String {
    val refresh = if (mode.refreshHz == mode.refreshHz.toInt().toFloat()) {
        mode.refreshHz.toInt().toString()
    } else {
        mode.refreshHz.toString()
    }
    val actual = String.format(Locale.US, "%.1f", actualHz)
    return "${mode.width}×${mode.height}  $refresh Hz  $actual Hz"
}

@Composable
fun ObtainedReadout(mode: VideoMode, actualHz: () -> Double, color: Color = Color.Unspecified) {
    var shown by remember { mutableStateOf(actualHz()) }
    DisposableEffect(Unit) {
        val handler = Handler(Looper.getMainLooper())
        val tick = object : Runnable {
            override fun run() {
                shown = actualHz()
                handler.postDelayed(this, 500)
            }
        }
        handler.post(tick)
        onDispose { handler.removeCallbacks(tick) }
    }
    Text(formatMode(mode, shown), color = color, fontSize = 20.sp)
}

@Composable
fun ControlPanel(
    state: PanelState,
    actions: PanelActions,
    actualHz: () -> Double,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.allocationFailed) Text(stringResource(R.string.alloc_failed))
        if (state.waiting) Text(stringResource(R.string.choose_output))
        if (state.saveMessage.isNotEmpty()) Text(state.saveMessage)
        if (state.desktopMessage.isNotEmpty()) {
            SelectionContainer { Text(state.desktopMessage) }
        }
        patternOrder.forEach { id ->
            val label = stringResource(patternNameRes(id))
            if (id == state.session.active) {
                Button(onClick = { actions.selectPattern(id) }, modifier = Modifier.fillMaxWidth()) {
                    Text(label)
                }
            } else {
                TextButton(onClick = { actions.selectPattern(id) }, modifier = Modifier.fillMaxWidth()) {
                    Text(label)
                }
            }
        }
        PatternEditor(state, actions)
        Text(stringResource(R.string.range))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RangeButton(stringResource(R.string.range_full), state.session.range == ColorRange.FULL) {
                actions.setRange(ColorRange.FULL)
            }
            RangeButton(stringResource(R.string.range_limited), state.session.range == ColorRange.LIMITED) {
                actions.setRange(ColorRange.LIMITED)
            }
        }
        OutputSection(state, actions, actualHz)
        Flag(stringResource(R.string.preview), state.session.previewEnabled, actions::setPreview)
        Flag(stringResource(R.string.bottom_screen), state.session.bottomScreenEnabled, actions::setBottom)
        Flag(stringResource(R.string.desktop), state.desktopOn, actions::setDesktop)
        OutlinedTextField(
            value = state.presetName,
            onValueChange = actions::setPresetName,
            label = { Text(stringResource(R.string.preset)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = actions::savePreset) { Text(stringResource(R.string.save)) }
            TextButton(onClick = actions::recallPreset) { Text(stringResource(R.string.recall)) }
            TextButton(onClick = actions::deletePreset) { Text(stringResource(R.string.delete)) }
        }
        state.presets.forEach { preset ->
            TextButton(onClick = { actions.setPresetName(preset.name) }, modifier = Modifier.fillMaxWidth()) {
                Text(preset.name)
            }
        }
    }
}

@Composable
private fun OutputSection(state: PanelState, actions: PanelActions, actualHz: () -> Double) {
    if (state.externals.size > 1) {
        state.externals.forEach { display ->
            val label = "Sortie ${display.id}  ${display.current.width}×${display.current.height}"
            TextButton(onClick = { actions.chooseExternal(display.id) }, modifier = Modifier.fillMaxWidth()) {
                Text(label)
            }
        }
    }
    if (state.noOutput) {
        Text(stringResource(R.string.no_output))
        if (state.obtained.width > 0) ObtainedReadout(state.obtained, actualHz)
        return
    }
    if (state.waiting) return
    ObtainedReadout(state.obtained, actualHz)
    state.modes.forEach { mode ->
        val selected = sameMode(mode, state.obtained)
        val label = "${mode.width}×${mode.height}  ${mode.refreshHz} Hz"
        if (selected) {
            Button(onClick = { actions.requestMode(mode) }, modifier = Modifier.fillMaxWidth()) { Text(label) }
        } else {
            TextButton(onClick = { actions.requestMode(mode) }, modifier = Modifier.fillMaxWidth()) { Text(label) }
        }
    }
}

private fun sameMode(a: VideoMode, b: VideoMode): Boolean =
    a.width == b.width && a.height == b.height && abs(a.refreshHz - b.refreshHz) <= 0.5f

@Composable
private fun RangeButton(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) Button(onClick = onClick) { Text(label) } else TextButton(onClick = onClick) { Text(label) }
}

@Composable
private fun Flag(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun PatternEditor(state: PanelState, actions: PanelActions) {
    when (val params = state.session.params) {
        is GridParams -> GridEditor(params, actions)
        is LineParams -> LineEditor(params, actions)
        is SolidParams -> SolidEditor(params, actions)
        is TextParams -> TextEditor(params, actions)
        is BarsParams -> Choices("Niveau", listOf(BarLevel.FULL to "100 %", BarLevel.SEVENTY_FIVE to "75 %"), params.level) {
            actions.replaceParams(params.copy(level = it))
        }
        is GrayParams -> Choices(
            "Gris",
            listOf(GrayMode.RAMP to "Rampe", GrayMode.STEPS_8 to "8", GrayMode.STEPS_16 to "16", GrayMode.STEPS_32 to "32"),
            params.mode,
        ) { actions.replaceParams(params.copy(mode = it)) }
        is CheckerParams -> CheckerEditor(params, actions)
        is GeometryParams -> GeometryEditor(params, actions)
        is LedParams -> LedEditor(params, state.outputWidth, state.outputHeight, actions)
        is OverscanParams -> OverscanEditor(params, actions)
        is SharpnessParams -> Choices(
            "Axe",
            listOf(SharpnessAxis.VERTICAL to "Vertical", SharpnessAxis.HORIZONTAL to "Horizontal", SharpnessAxis.SPLIT to "Coupé"),
            params.axis,
        ) { actions.replaceParams(params.copy(axis = it)) }
        is BoxParams -> BoxEditor(params, state.outputWidth, state.outputHeight, actions)
        is RatioParams -> RatioEditor(params, actions)
    }
}

@Composable
private fun GridEditor(params: GridParams, actions: PanelActions) {
    IntSlider("Pas", params.pitch, 1..1024) { actions.replaceParams(params.copy(pitch = it)) }
    IntSlider("Épaisseur", params.thickness, 1..128) { actions.replaceParams(params.copy(thickness = it)) }
    RgbEditor("Trait", params.line) { actions.replaceParams(params.copy(line = it)) }
    RgbEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
    Choices(
        "Défilement",
        listOf(Scroll.NONE to "Aucun", Scroll.HORIZONTAL to "Horizontal", Scroll.VERTICAL to "Vertical", Scroll.DIAGONAL_DOWN_RIGHT to "Diagonal"),
        params.scroll,
    ) { actions.replaceParams(params.copy(scroll = it)) }
    DoubleSlider("Vitesse", params.speedPxPerSecond, 0.0..4000.0) { actions.replaceParams(params.copy(speedPxPerSecond = it)) }
    Choices("Coins", listOf(Corners.HIDDEN to "Masqués", Corners.L to "L", Corners.TICKS to "Repères"), params.corners) {
        actions.replaceParams(params.copy(corners = it))
    }
}

@Composable
private fun LineEditor(params: LineParams, actions: PanelActions) {
    Choices(
        "Sens",
        listOf(Direction.VERTICAL to "Verticale", Direction.HORIZONTAL to "Horizontale", Direction.DIAGONAL_BACK to "\\", Direction.DIAGONAL_FORWARD to "/"),
        params.direction,
    ) { actions.replaceParams(params.copy(direction = it)) }
    IntSlider("Épaisseur", params.thickness, 1..128) { actions.replaceParams(params.copy(thickness = it)) }
    DoubleSlider("Vitesse", params.speedPxPerSecond, 0.0..4000.0) { actions.replaceParams(params.copy(speedPxPerSecond = it)) }
    RgbEditor("Trait", params.line) { actions.replaceParams(params.copy(line = it)) }
    RgbEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
}

@Composable
private fun SolidEditor(params: SolidParams, actions: PanelActions) {
    Choices(
        "Couleur",
        listOf(
            SolidChoice.BLACK to "Noir",
            SolidChoice.WHITE to "Blanc",
            SolidChoice.RED to "Rouge",
            SolidChoice.GREEN to "Vert",
            SolidChoice.BLUE to "Bleu",
            SolidChoice.CYAN to "Cyan",
            SolidChoice.MAGENTA to "Magenta",
            SolidChoice.YELLOW to "Jaune",
            SolidChoice.CUSTOM to "Libre",
        ),
        params.choice,
    ) { actions.replaceParams(params.copy(choice = it)) }
    RgbEditor("RVB", params.custom) { actions.replaceParams(params.copy(choice = SolidChoice.CUSTOM, custom = it)) }
}

@Composable
private fun TextEditor(params: TextParams, actions: PanelActions) {
    OutlinedTextField(
        value = params.text,
        onValueChange = { actions.replaceParams(params.copy(text = it)) },
        label = { Text("Texte") },
        modifier = Modifier.fillMaxWidth(),
    )
    IntSlider("Taille", params.sizePx, 1..512) { actions.replaceParams(params.copy(sizePx = it)) }
    RgbEditor("Couleur", params.foreground) { actions.replaceParams(params.copy(foreground = it)) }
    Flag("Plaque", params.plate) { actions.replaceParams(params.copy(plate = it)) }
    RgbEditor("Plaque", params.plateColor) { actions.replaceParams(params.copy(plateColor = it)) }
    Choices(
        "Ancre",
        listOf(
            Anchor.TOP_LEFT to "Haut gauche",
            Anchor.TOP_CENTER to "Haut",
            Anchor.TOP_RIGHT to "Haut droite",
            Anchor.MID_LEFT to "Gauche",
            Anchor.CENTER to "Centre",
            Anchor.MID_RIGHT to "Droite",
            Anchor.BOTTOM_LEFT to "Bas gauche",
            Anchor.BOTTOM_CENTER to "Bas",
            Anchor.BOTTOM_RIGHT to "Bas droite",
        ),
        params.anchor,
    ) { actions.replaceParams(params.copy(anchor = it)) }
    IntSlider("Marge", params.marginPx, 0..512) { actions.replaceParams(params.copy(marginPx = it)) }
}

@Composable
private fun CheckerEditor(params: CheckerParams, actions: PanelActions) {
    IntSlider("Case", params.cell, 1..512) { actions.replaceParams(params.copy(cell = it)) }
    RgbEditor("A", params.colorA) { actions.replaceParams(params.copy(colorA = it, colorsCustom = true)) }
    RgbEditor("B", params.colorB) { actions.replaceParams(params.copy(colorB = it, colorsCustom = true)) }
}

@Composable
private fun GeometryEditor(params: GeometryParams, actions: PanelActions) {
    Flag("Cercle", params.circle) { actions.replaceParams(params.copy(circle = it)) }
    Flag("Croix", params.cross) { actions.replaceParams(params.copy(cross = it)) }
    Flag("Cadre", params.frame) { actions.replaceParams(params.copy(frame = it)) }
    Flag("Coins", params.corners) { actions.replaceParams(params.copy(corners = it)) }
    RgbEditor("Trait", params.foreground) { actions.replaceParams(params.copy(foreground = it)) }
    RgbEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
}

@Composable
private fun LedEditor(params: LedParams, outputWidth: Int, outputHeight: Int, actions: PanelActions) {
    IntSlider("Panneau L", params.panelW, 1..4096) { actions.setLed(params.copy(panelW = it)) }
    IntSlider("Panneau H", params.panelH, 1..4096) { actions.setLed(params.copy(panelH = it)) }
    IntSlider("Colonnes", params.columns, 1..256) { actions.setLed(params.copy(columns = it)) }
    IntSlider("Lignes", params.rows, 1..256) { actions.setLed(params.copy(rows = it)) }
    RgbEditor("Joint", params.seam) { actions.setLed(params.copy(seam = it)) }
    Flag("Numéros", params.numbers) { actions.setLed(params.copy(numbers = it)) }
    Choices(
        "Placement",
        listOf(LedPlacement.ONE_TO_ONE to "1:1", LedPlacement.INTEGER to "Entier", LedPlacement.FILL to "Remplissage"),
        params.placement,
    ) { actions.setLed(params.copy(placement = it)) }
    val spanX = outputWidth.coerceAtLeast(0)
    val spanY = outputHeight.coerceAtLeast(0)
    IntSlider("Offset X", params.offsetX, -spanX..spanX) { actions.setLed(params.copy(offsetX = it)) }
    IntSlider("Offset Y", params.offsetY, -spanY..spanY) { actions.setLed(params.copy(offsetY = it)) }
    if (params.placement == LedPlacement.INTEGER &&
        integerScale(params.panelW * params.columns, params.panelH * params.rows, outputWidth, outputHeight) == null
    ) {
        Text(stringResource(R.string.integer_scale))
    }
}

@Composable
private fun OverscanEditor(params: OverscanParams, actions: PanelActions) {
    IntSlider("Marge", params.percent, 0..100) { actions.replaceParams(params.copy(percent = it)) }
    RgbEditor("Cadre", params.foreground) { actions.replaceParams(params.copy(foreground = it)) }
    RgbEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
}

@Composable
private fun BoxEditor(params: BoxParams, outputWidth: Int, outputHeight: Int, actions: PanelActions) {
    val maxSide = minOf(outputWidth, outputHeight).coerceAtLeast(1)
    IntSlider("Côté", params.side, 1..maxSide) { actions.replaceParams(params.copy(side = it)) }
    DoubleSlider("Vitesse", params.speedPxPerSecond, 0.0..4000.0) { actions.replaceParams(params.copy(speedPxPerSecond = it)) }
    RgbEditor("Couleur", params.foreground) { actions.replaceParams(params.copy(foreground = it)) }
    RgbEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
}

@Composable
private fun RatioEditor(params: RatioParams, actions: PanelActions) {
    Choices(
        "Ratio",
        listOf(Aspect.R4_3 to "4:3", Aspect.R16_9 to "16:9", Aspect.R21_9 to "21:9", Aspect.R1_1 to "1:1"),
        params.aspect,
    ) { actions.replaceParams(params.copy(aspect = it)) }
    RgbEditor("Cadre", params.foreground) { actions.replaceParams(params.copy(foreground = it)) }
    RgbEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
}

@Composable
private fun <T> Choices(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Text(label)
    options.forEach { (value, name) ->
        if (value == selected) {
            Button(onClick = { onSelect(value) }, modifier = Modifier.fillMaxWidth()) { Text(name) }
        } else {
            TextButton(onClick = { onSelect(value) }, modifier = Modifier.fillMaxWidth()) { Text(name) }
        }
    }
}

@Composable
private fun IntSlider(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    val upper = range.last.coerceAtLeast(range.first)
    val shown = value.coerceIn(range.first, upper)
    Text("$label $shown")
    if (range.first >= range.last) return
    Slider(
        value = shown.toFloat(),
        onValueChange = { onChange(it.roundToInt().coerceIn(range)) },
        valueRange = range.first.toFloat()..range.last.toFloat(),
    )
}

@Composable
private fun DoubleSlider(label: String, value: Double, range: ClosedFloatingPointRange<Double>, onChange: (Double) -> Unit) {
    Text("$label ${value.toInt()}")
    Slider(
        value = value.toFloat().coerceIn(range.start.toFloat(), range.endInclusive.toFloat()),
        onValueChange = { onChange(it.toDouble().coerceIn(range.start, range.endInclusive)) },
        valueRange = range.start.toFloat()..range.endInclusive.toFloat(),
    )
}

@Composable
private fun RgbEditor(label: String, color: Rgb, onChange: (Rgb) -> Unit) {
    Text(label)
    IntSlider("R", color.r, 0..255) { onChange(color.copy(r = it)) }
    IntSlider("G", color.g, 0..255) { onChange(color.copy(g = it)) }
    IntSlider("B", color.b, 0..255) { onChange(color.copy(b = it)) }
}
