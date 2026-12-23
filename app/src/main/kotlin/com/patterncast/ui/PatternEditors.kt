@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.patterncast.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.patterncast.app.R
import com.patterncast.core.color.Rgb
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
import com.patterncast.core.pattern.LedLineLayer
import com.patterncast.core.pattern.LedNumbering
import com.patterncast.core.pattern.LedParams
import com.patterncast.core.pattern.LedPlacement
import com.patterncast.core.pattern.LineParams
import com.patterncast.core.pattern.OverscanParams
import com.patterncast.core.pattern.PatternParams
import com.patterncast.core.pattern.RatioParams
import com.patterncast.core.pattern.Scroll
import com.patterncast.core.pattern.SharpnessAxis
import com.patterncast.core.pattern.SharpnessParams
import com.patterncast.core.pattern.SolidChoice
import com.patterncast.core.pattern.SolidParams
import com.patterncast.core.pattern.TextParams
import com.patterncast.core.pattern.Travel
import com.patterncast.core.pattern.integerScale
import com.patterncast.core.pattern.rememberedMotion
import com.patterncast.core.pattern.shownTravel
import com.patterncast.core.pattern.uiDirection
import com.patterncast.core.pattern.uiTravel
import com.patterncast.core.pattern.withMotion
import com.patterncast.core.pattern.withTravel
import kotlin.math.roundToInt

private val speedRange = 1..4000

@Composable
internal fun PatternEditor(state: PanelState, actions: PanelActions) {
    when (val params = state.session.params) {
        is GridParams -> GridEditor(params, actions)
        is LineParams -> LineEditor(params, actions)
        is SolidParams -> SolidEditor(params, actions)
        is TextParams -> TextEditor(params) { actions.replaceParams(it) }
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
    val moving = params.scroll != Scroll.NONE
    if (moving) {
        val motion = params.rememberedMotion()
        Choices(
            "Sens",
            listOf(
                Scroll.HORIZONTAL to "Horizontal",
                Scroll.VERTICAL to "Vertical",
                Scroll.DIAGONAL to "Diagonale",
                Scroll.CROSS to "Croix",
            ),
            motion,
        ) { actions.replaceParams(params.withMotion(it)) }
        if (motion == Scroll.DIAGONAL || motion == Scroll.CROSS) {
            TravelPad(params.shownTravel()) { actions.replaceParams(params.withMotion(motion, it)) }
        }
        if (motion != Scroll.CROSS) {
            Stepper("Pas", params.pitch, 1..1024) { actions.replaceParams(params.copy(pitch = it)) }
        }
        Stepper("Épaisseur", params.thickness, 1..128) { actions.replaceParams(params.copy(thickness = it)) }
        Stepper("Vitesse", params.speedPxPerSecond.toInt(), speedRange) {
            actions.replaceParams(params.copy(speedPxPerSecond = it.toDouble()))
        }
    } else {
        Stepper("Pas", params.pitch, 1..1024) { actions.replaceParams(params.copy(pitch = it)) }
        Stepper("Épaisseur", params.thickness, 1..128) { actions.replaceParams(params.copy(thickness = it)) }
    }
    ColorEditor("Trait", params.line) { actions.replaceParams(params.copy(line = it)) }
    ColorEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
    Choices("Coins", listOf(Corners.HIDDEN to "Masqués", Corners.L to "L", Corners.TICKS to "Repères"), params.corners) {
        actions.replaceParams(params.copy(corners = it))
    }
}

@Composable
private fun LineEditor(params: LineParams, actions: PanelActions) {
    Choices(
        "Sens",
        listOf(
            Direction.VERTICAL to "Verticale",
            Direction.HORIZONTAL to "Horizontale",
            Direction.DIAGONAL to "Diagonale",
        ),
        params.uiDirection(),
    ) { actions.replaceParams(params.copy(direction = it)) }
    if (params.uiDirection() == Direction.DIAGONAL) {
        TravelPad(params.uiTravel()) { actions.replaceParams(params.withTravel(it)) }
    }
    Stepper("Épaisseur", params.thickness, 1..128) { actions.replaceParams(params.copy(thickness = it)) }
    Stepper("Vitesse", params.speedPxPerSecond.toInt(), speedRange) {
        actions.replaceParams(params.copy(speedPxPerSecond = it.toDouble()))
    }
    ColorEditor("Trait", params.line) { actions.replaceParams(params.copy(line = it)) }
    ColorEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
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
    if (params.choice == SolidChoice.CUSTOM) {
        RgbSliders(params.custom) { actions.replaceParams(params.copy(custom = it)) }
    }
}

@Composable
internal fun TextOverlayPage(params: TextParams, shown: Boolean, actions: PanelActions) {
    Flag("Afficher le texte", shown, actions::setShowText)
    TextEditor(params, actions::setText)
}

@Composable
private fun TextEditor(params: TextParams, onChange: (TextParams) -> Unit) {
    OutlinedTextField(
        value = params.text,
        onValueChange = { onChange(params.copy(text = it)) },
        label = { Text("Texte") },
        modifier = Modifier.fillMaxWidth(),
    )
    Stepper("Taille", params.sizePx, 1..512) { onChange(params.copy(sizePx = it)) }
    ColorEditor("Couleur", params.foreground) { onChange(params.copy(foreground = it)) }
    Flag("Plaque", params.plate) { onChange(params.copy(plate = it)) }
    ColorEditor("Plaque", params.plateColor) { onChange(params.copy(plateColor = it)) }
    Flag("Fond sur les espaces", params.plateSpaces) { onChange(params.copy(plateSpaces = it)) }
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
    ) { onChange(params.copy(anchor = it)) }
    Stepper("Marge", params.marginPx, 0..512) { onChange(params.copy(marginPx = it)) }
}

@Composable
private fun CheckerEditor(params: CheckerParams, actions: PanelActions) {
    Stepper("Case", params.cell, 1..512) { actions.replaceParams(params.copy(cell = it)) }
    ColorEditor("A", params.colorA) { actions.replaceParams(params.copy(colorA = it, colorsCustom = true)) }
    ColorEditor("B", params.colorB) { actions.replaceParams(params.copy(colorB = it, colorsCustom = true)) }
}

@Composable
private fun GeometryEditor(params: GeometryParams, actions: PanelActions) {
    Flag("Cercle", params.circle) { actions.replaceParams(params.copy(circle = it)) }
    Flag("Croix", params.cross) { actions.replaceParams(params.copy(cross = it)) }
    Flag("Cadre", params.frame) { actions.replaceParams(params.copy(frame = it)) }
    Flag("Coins", params.corners) { actions.replaceParams(params.copy(corners = it)) }
    Stepper("Épaisseur", params.thickness, 1..128) { actions.replaceParams(params.copy(thickness = it)) }
    ColorEditor("Trait", params.foreground) { actions.replaceParams(params.copy(foreground = it)) }
    ColorEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
}

@Composable
private fun LedEditor(params: LedParams, outputWidth: Int, outputHeight: Int, actions: PanelActions) {
    val separator = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
    FieldPair(
        { Stepper("Panneau H", params.panelH, 1..4096) { actions.setLed(params.copy(panelH = it)) } },
        { Stepper("Panneau L", params.panelW, 1..4096) { actions.setLed(params.copy(panelW = it)) } },
        separator,
    )
    HorizontalDivider(thickness = 1.dp, color = separator)
    FieldPair(
        { Stepper("Colonnes", params.columns, 1..256) { actions.setLed(params.copy(columns = it)) } },
        { Stepper("Lignes", params.rows, 1..256) { actions.setLed(params.copy(rows = it)) } },
        separator,
    )
    val motion = if (params.motion == Scroll.DIAGONAL_DOWN_RIGHT) Scroll.DIAGONAL else params.motion
    val motionName = when (motion) {
        Scroll.NONE -> "Désactivé"
        Scroll.VERTICAL -> "Vertical"
        Scroll.DIAGONAL -> "Diagonale"
        Scroll.CROSS -> "Croix"
        else -> "Horizontal"
    }
    val summary = if (motion == Scroll.NONE) "Désactivé" else "$motionName · ${params.speedPxPerSecond.toInt()}"
    Disclosure("Défilement lignes", summary) {
        Choices(
            "",
            listOf(
                Scroll.NONE to "Désactivé",
                Scroll.HORIZONTAL to "Horizontal",
                Scroll.VERTICAL to "Vertical",
                Scroll.DIAGONAL to "Diagonale",
                Scroll.CROSS to "Croix",
            ),
            motion,
        ) { actions.setLed(params.copy(motion = it)) }
        if (motion == Scroll.DIAGONAL || motion == Scroll.CROSS) {
            TravelPad(params.travel) { actions.setLed(params.copy(travel = it)) }
        }
        Stepper("Vitesse", params.speedPxPerSecond.toInt(), speedRange) {
            actions.setLed(params.copy(speedPxPerSecond = it.toDouble()))
        }
        Stepper("Nombre", params.lineCount, 1..128) { actions.setLed(params.copy(lineCount = it)) }
        Choices(
            "Calque",
            listOf(LedLineLayer.OVER to "Par-dessus", LedLineLayer.INTERIOR to "Intérieur"),
            params.lineLayer,
        ) { actions.setLed(params.copy(lineLayer = it)) }
        ColorEditor("Couleur", params.lineColor) { actions.setLed(params.copy(lineColor = it)) }
        Stepper("Épaisseur", params.lineThickness, 1..128) { actions.setLed(params.copy(lineThickness = it)) }
    }
    val seamName = namedColors.firstOrNull { it.rgb == params.seam.coerceBytes() }?.label
    val contourSummary = listOfNotNull(seamName, "ép. ${params.seamThickness}").joinToString(" · ")
    Disclosure("Contours", contourSummary) {
        ColorEditor("Couleur", params.seam) { actions.setLed(params.copy(seam = it)) }
        Stepper("Épaisseur", params.seamThickness, 1..128) { actions.setLed(params.copy(seamThickness = it)) }
    }
    val numbering = if (!params.numbers) LedNumbering.OFF else params.numbering
    Choices(
        "Numérotation",
        listOf(
            LedNumbering.SERIES to "Série 1, 2, 3, 4",
            LedNumbering.ALPHANUMERIC to "Alphanumérique A1, B2, C3",
            LedNumbering.OFF to "Désactivé",
        ),
        numbering,
    ) { actions.setLed(params.copy(numbers = it != LedNumbering.OFF, numbering = it)) }
    val placementName = when (params.placement) {
        LedPlacement.ONE_TO_ONE -> "1:1"
        LedPlacement.INTEGER -> "Entier"
        LedPlacement.FILL -> "Remplissage"
    }
    Disclosure("Placement / Scale", "$placementName · ${params.offsetX}, ${params.offsetY}") {
        Choices(
            "",
            listOf(LedPlacement.ONE_TO_ONE to "1:1", LedPlacement.INTEGER to "Entier", LedPlacement.FILL to "Remplissage"),
            params.placement,
        ) { actions.setLed(params.copy(placement = it)) }
        val spanX = outputWidth.coerceAtLeast(0)
        val spanY = outputHeight.coerceAtLeast(0)
        Stepper("Offset X", params.offsetX, -spanX..spanX) { actions.setLed(params.copy(offsetX = it)) }
        Stepper("Offset Y", params.offsetY, -spanY..spanY) { actions.setLed(params.copy(offsetY = it)) }
        if (params.placement == LedPlacement.INTEGER &&
            integerScale(params.panelW * params.columns, params.panelH * params.rows, outputWidth, outputHeight) == null
        ) {
            Text(stringResource(R.string.integer_scale))
        }
    }
}

@Composable
private fun OverscanEditor(params: OverscanParams, actions: PanelActions) {
    Stepper("Marge", params.percent, 0..100) { actions.replaceParams(params.copy(percent = it)) }
    ColorEditor("Cadre", params.foreground) { actions.replaceParams(params.copy(foreground = it)) }
    ColorEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
}

@Composable
private fun BoxEditor(params: BoxParams, outputWidth: Int, outputHeight: Int, actions: PanelActions) {
    val maxSide = minOf(outputWidth, outputHeight).coerceAtLeast(1)
    Stepper("Côté", params.side, 1..maxSide) { actions.replaceParams(params.copy(side = it)) }
    Stepper("Vitesse", params.speedPxPerSecond.toInt(), speedRange) {
        actions.replaceParams(params.copy(speedPxPerSecond = it.toDouble()))
    }
    ColorEditor("Couleur", params.foreground) { actions.replaceParams(params.copy(foreground = it)) }
    ColorEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
}

@Composable
private fun RatioEditor(params: RatioParams, actions: PanelActions) {
    Choices(
        "Ratio",
        listOf(Aspect.R4_3 to "4:3", Aspect.R16_9 to "16:9", Aspect.R21_9 to "21:9", Aspect.R1_1 to "1:1"),
        params.aspect,
    ) { actions.replaceParams(params.copy(aspect = it)) }
    ColorEditor("Cadre", params.foreground) { actions.replaceParams(params.copy(foreground = it)) }
    ColorEditor("Fond", params.background) { actions.replaceParams(params.copy(background = it)) }
}

@Composable
internal fun TravelPad(selected: Travel, onSelect: (Travel) -> Unit) {
    Text("Direction")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Travel.UP_LEFT to "↖ Haut-gauche",
            Travel.UP_RIGHT to "↗ Haut-droite",
            Travel.DOWN_LEFT to "↙ Bas-gauche",
            Travel.DOWN_RIGHT to "↘ Bas-droite",
        ).forEach { (travel, label) ->
            ChoiceButton(label, travel == selected) { onSelect(travel) }
        }
    }
}

@Composable
internal fun <T> Choices(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    if (label.isNotEmpty()) Text(label)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, name) ->
            ChoiceButton(name, value == selected) { onSelect(value) }
        }
    }
}

@Composable
private fun ChoiceButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val modifier = Modifier.heightIn(min = 48.dp)
    if (selected) {
        Button(onClick = onClick, modifier = modifier) { Text(label) }
    } else {
        TextButton(onClick = onClick, modifier = modifier) { Text(label) }
    }
}

@Composable
private fun FieldPair(
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
    separator: Color,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 440.dp) {
            // Side by side, the number fields would be too narrow to show three digits.
            Column {
                left()
                right()
            }
        } else {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Column(Modifier.weight(1f)) { left() }
                VerticalDivider(modifier = Modifier.padding(horizontal = 12.dp), thickness = 1.dp, color = separator)
                Column(Modifier.weight(1f)) { right() }
            }
        }
    }
}

@Composable
private fun Disclosure(title: String, summary: String, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val shape = MaterialTheme.shapes.small
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, shape)
            .border(1.dp, MaterialTheme.colorScheme.primary, shape)
            .clickable { open = !open }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title)
        Text(summary, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        Icon(
            if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = if (open) "Replier" else "Déplier",
        )
    }
    if (open) content()
}

@Composable
internal fun Flag(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
internal fun Stepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    var draft by remember(value) { mutableStateOf(value.toString()) }
    val focus = LocalFocusManager.current
    Text(label)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(
            onClick = { onChange(step(value, range, -1)) },
            enabled = value > range.first,
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text("−") }
        OutlinedTextField(
            value = draft,
            onValueChange = { incoming ->
                if (!incoming.isAllowedNumber(range.first < 0)) return@OutlinedTextField
                draft = incoming
                val number = incoming.toIntOrNull() ?: return@OutlinedTextField
                if (number in range) onChange(number)
            },
            modifier = Modifier.weight(1f).onFocusChanged { state ->
                if (!state.isFocused) draft = value.toString()
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        )
        TextButton(
            onClick = { onChange(step(value, range, 1)) },
            enabled = value < range.last,
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text("+") }
    }
}

private fun step(value: Int, range: IntRange, delta: Int): Int = when {
    range.isEmpty() -> value
    delta < 0 && value > range.last -> range.last
    delta > 0 && value < range.first -> range.first
    else -> (value + delta).coerceIn(range.first, range.last)
}

private fun String.isAllowedNumber(allowNegative: Boolean): Boolean {
    if (isEmpty()) return true
    val body = if (allowNegative && startsWith("-")) drop(1) else this
    return body.all { it.isDigit() }
}

private data class NamedColor(val label: String, val rgb: Rgb)

private val namedColors = listOf(
    NamedColor("Noir", Rgb(0, 0, 0)),
    NamedColor("Blanc", Rgb(255, 255, 255)),
    NamedColor("Rouge", Rgb(255, 0, 0)),
    NamedColor("Vert", Rgb(0, 255, 0)),
    NamedColor("Bleu", Rgb(0, 0, 255)),
    NamedColor("Cyan", Rgb(0, 255, 255)),
    NamedColor("Magenta", Rgb(255, 0, 255)),
    NamedColor("Jaune", Rgb(255, 255, 0)),
)

@Composable
private fun ColorEditor(label: String, color: Rgb, onChange: (Rgb) -> Unit) {
    val bytes = color.coerceBytes()
    val match = namedColors.firstOrNull { it.rgb == bytes }
    var custom by remember(bytes) { mutableStateOf(match == null) }
    Text(label)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        namedColors.forEach { named ->
            ChoiceButton(named.label, !custom && match == named) {
                custom = false
                onChange(named.rgb)
            }
        }
        ChoiceButton("Libre", custom) { custom = true }
    }
    if (custom) RgbSliders(bytes, onChange)
}

@Composable
private fun RgbSliders(color: Rgb, onChange: (Rgb) -> Unit) {
    val bytes = color.coerceBytes()
    ChannelSlider("R", bytes.r) { onChange(bytes.copy(r = it)) }
    ChannelSlider("G", bytes.g) { onChange(bytes.copy(g = it)) }
    ChannelSlider("B", bytes.b) { onChange(bytes.copy(b = it)) }
}

@Composable
private fun ChannelSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    val shown = value.coerceIn(0, 255)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, modifier = Modifier.padding(end = 4.dp))
        Slider(
            value = shown.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f),
        )
        TappableChannel(shown, onChange)
    }
}

@Composable
private fun TappableChannel(value: Int, onChange: (Int) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember(value) { mutableStateOf(value.toString()) }
    val focusRequester = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    if (!editing) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .border(1.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                .clickable { editing = true }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(value.toString())
            Icon(Icons.Filled.Edit, contentDescription = "Saisir", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        }
    } else {
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
        OutlinedTextField(
            value = draft,
            onValueChange = { incoming ->
                if (!incoming.isAllowedNumber(false)) return@OutlinedTextField
                draft = incoming
                val number = incoming.toIntOrNull() ?: return@OutlinedTextField
                if (number in 0..255) onChange(number)
            },
            modifier = Modifier
                .size(width = 88.dp, height = 56.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { state ->
                    if (!state.isFocused) editing = false
                },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        )
    }
}
