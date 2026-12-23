package com.patterncast.ui

import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.patterncast.app.PatternRuntime
import com.patterncast.app.R
import com.patterncast.core.color.ColorRange
import com.patterncast.core.display.ADB_GRANT_COMMAND
import com.patterncast.core.display.KnownDisplay
import com.patterncast.core.pattern.GridParams
import com.patterncast.core.pattern.LedParams
import com.patterncast.core.pattern.PatternId
import com.patterncast.core.pattern.PatternParams
import com.patterncast.core.pattern.Scroll
import com.patterncast.core.pattern.TextParams
import com.patterncast.core.session.Preset
import com.patterncast.core.session.Session
import com.patterncast.core.session.ThemeChoice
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
    val modeMessage: String,
    val allocationFailed: Boolean,
    val presetName: String,
    val outputWidth: Int,
    val outputHeight: Int,
    val showDesktopHelp: Boolean,
    val canWriteDesktop: Boolean,
    val desktopDenied: Boolean,
)

interface PanelActions {
    fun openPattern(id: PatternId, animatedGrid: Boolean = false)
    fun replaceParams(params: PatternParams)
    fun setRange(range: ColorRange)
    fun setLed(params: LedParams)
    fun setShowText(enabled: Boolean)
    fun setText(params: TextParams)
    fun setPreview(enabled: Boolean)
    fun setBottom(enabled: Boolean)
    fun setDesktop(enabled: Boolean)
    fun requestMode(mode: VideoMode)
    fun setPresetName(name: String)
    fun savePreset()
    fun recallPreset(name: String)
    fun deletePreset(name: String)
    fun chooseExternal(id: Int)
    fun setTheme(theme: ThemeChoice)
    fun recheckDesktop()
    fun closeDesktopHelp()
    fun dismissNotices()
    fun exitApp()
}

private enum class MenuPage(val label: Int, val icon: ImageVector) {
    MIRE(R.string.menu_pattern, Icons.Filled.GridView),
    TEXT(R.string.pattern_text, Icons.Filled.TextFields),
    SETTINGS(R.string.menu_settings, Icons.Filled.Settings),
    OUTPUT(R.string.menu_output, Icons.Filled.Tv),
    PRESETS(R.string.menu_presets, Icons.Filled.Bookmarks),
}

private data class CatalogEntry(val id: PatternId, val animatedGrid: Boolean, val label: Int)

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

fun formatMode(mode: VideoMode, actualHz: Double): String {
    val nearest = mode.refreshHz.roundToInt()
    val refresh = if (abs(mode.refreshHz - nearest) < 0.05f) {
        nearest.toString()
    } else {
        String.format(Locale.US, "%.2f", mode.refreshHz)
    }
    val size = "${mode.width}×${mode.height}  $refresh Hz"
    return if (actualHz >= 1.0) "$size  ${actualHz.roundToInt()} Hz" else size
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlPanel(
    state: PanelState,
    actions: PanelActions,
    actualHz: () -> Double,
    modifier: Modifier = Modifier,
) {
    PatternRuntime.watchTick()
    val state = PatternRuntime.panelState()
    PatternTheme(state.session.theme) {
    var page by rememberSaveable { mutableStateOf(MenuPage.MIRE) }
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var allocDismissed by rememberSaveable { mutableStateOf(false) }
    val notices = noticeLines(state, allocDismissed)
    BackHandler(enabled = !showSheet && !state.showDesktopHelp && notices.isEmpty()) {
        if (page != MenuPage.MIRE) page = MenuPage.MIRE else actions.exitApp()
    }
    LaunchedEffect(page) {
        if (page == MenuPage.SETTINGS) actions.recheckDesktop()
    }
    LaunchedEffect(state.allocationFailed) {
        if (!state.allocationFailed) allocDismissed = false
    }
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(patternTitle(state), style = MaterialTheme.typography.titleMedium)
            ObtainedReadout(state.obtained, actualHz)
        }
        MenuBar(page) { page = it }
        // One scroll position per page, so a page always opens at its top.
        val scroll = key(page) { rememberScrollState() }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (page) {
                MenuPage.MIRE -> MirePage(state, actions) { showSheet = true }
                MenuPage.TEXT -> TextOverlayPage(state.session.text, state.session.showText, actions)
                MenuPage.SETTINGS -> SettingsPage(state, actions)
                MenuPage.OUTPUT -> OutputPage(state, actions)
                MenuPage.PRESETS -> PresetPage(state, actions)
            }
        }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    if (showSheet) {
        ModalBottomSheet(onDismissRequest = { showSheet = false }, sheetState = sheetState) {
            CatalogSheet(state, actions) { showSheet = false }
        }
    }
    if (state.showDesktopHelp) DesktopDialog(state, actions)
    if (notices.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = {
                allocDismissed = true
                actions.dismissNotices()
            },
            confirmButton = {
                TextButton(onClick = {
                    allocDismissed = true
                    actions.dismissNotices()
                }) { Text(stringResource(R.string.ok)) }
            },
            text = { Text(notices.joinToString("\n")) },
        )
    }
    }
}

@Composable
private fun patternTitle(state: PanelState): String {
    val params = state.session.params
    if (params is GridParams && params.scroll != Scroll.NONE) return stringResource(R.string.pattern_grid_animated)
    return stringResource(patternNameRes(state.session.active))
}

private fun noticeLines(state: PanelState, allocDismissed: Boolean): List<String> = buildList {
    if (state.allocationFailed && !allocDismissed) add("Allocation impossible.")
    if (state.saveMessage.isNotEmpty()) add(state.saveMessage)
    if (state.modeMessage.isNotEmpty()) add(state.modeMessage)
    if (state.desktopMessage.isNotEmpty()) add(state.desktopMessage)
}

@Composable
private fun MenuBar(page: MenuPage, onSelect: (MenuPage) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val showLabels = maxWidth >= 440.dp
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
            MenuPage.entries.forEach { item ->
                val selected = item == page
                val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    Modifier.weight(1f).heightIn(min = 48.dp).padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    TextButton(onClick = { onSelect(item) }, modifier = Modifier.fillMaxWidth()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(item.icon, contentDescription = stringResource(item.label), tint = tint)
                            if (showLabels) {
                                Text(
                                    stringResource(item.label),
                                    color = tint,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MirePage(state: PanelState, actions: PanelActions, onChange: () -> Unit) {
    Button(onClick = onChange, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(stringResource(R.string.change_pattern))
    }
    PatternEditor(state, actions)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogSheet(state: PanelState, actions: PanelActions, onChosen: () -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CatalogGroup(stringResource(R.string.group_geometry), geometryEntries, state, actions, onChosen)
        CatalogGroup(stringResource(R.string.group_color), colorEntries, state, actions, onChosen)
        CatalogGroup(stringResource(R.string.group_motion), motionEntries, state, actions, onChosen)
        CatalogGroup(stringResource(R.string.group_led), listOf(CatalogEntry(PatternId.LED, false, R.string.pattern_led)), state, actions, onChosen)
    }
}

private val geometryEntries = listOf(
    CatalogEntry(PatternId.GRID, false, R.string.pattern_grid),
    CatalogEntry(PatternId.LINE, false, R.string.pattern_line),
    CatalogEntry(PatternId.GEOMETRY, false, R.string.pattern_geometry),
    CatalogEntry(PatternId.OVERSCAN, false, R.string.pattern_overscan),
    CatalogEntry(PatternId.RATIO, false, R.string.pattern_ratio),
    CatalogEntry(PatternId.SHARPNESS, false, R.string.pattern_sharpness),
)

private val colorEntries = listOf(
    CatalogEntry(PatternId.SOLID, false, R.string.pattern_solid),
    CatalogEntry(PatternId.BARS, false, R.string.pattern_bars),
    CatalogEntry(PatternId.GRAY, false, R.string.pattern_gray),
    CatalogEntry(PatternId.CHECKER, false, R.string.pattern_checker),
)

private val motionEntries = listOf(
    CatalogEntry(PatternId.BOX, false, R.string.pattern_box),
    CatalogEntry(PatternId.GRID, true, R.string.pattern_grid_animated),
)

@Composable
private fun CatalogGroup(
    title: String,
    entries: List<CatalogEntry>,
    state: PanelState,
    actions: PanelActions,
    onChosen: () -> Unit,
) {
    Text(title, style = MaterialTheme.typography.titleSmall)
    entries.forEach { entry ->
        val params = state.session.params
        val gridMoving = params is GridParams && params.scroll != Scroll.NONE
        val selected = entry.id == state.session.active && entry.animatedGrid == (entry.id == PatternId.GRID && gridMoving)
        val label = stringResource(entry.label)
        val modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        val click = {
            actions.openPattern(entry.id, entry.animatedGrid)
            onChosen()
        }
        if (selected) {
            Button(onClick = click, modifier = modifier) { Text(label) }
        } else {
            TextButton(onClick = click, modifier = modifier) { Text(label) }
        }
    }
}

@Composable
private fun SettingsPage(state: PanelState, actions: PanelActions) {
    Text(stringResource(R.string.theme))
    Choices(
        "",
        listOf(
            ThemeChoice.SYSTEM to stringResource(R.string.theme_system),
            ThemeChoice.DARK to stringResource(R.string.theme_dark),
            ThemeChoice.LIGHT to stringResource(R.string.theme_light),
        ),
        state.session.theme,
        actions::setTheme,
    )
    Flag(stringResource(R.string.preview), state.session.previewEnabled, actions::setPreview)
    Flag(stringResource(R.string.bottom_screen), state.session.bottomScreenEnabled, actions::setBottom)
    DesktopSwitch(state, actions)
}

@Composable
private fun DesktopSwitch(state: PanelState, actions: PanelActions) {
    var shown by remember(state.desktopOn) { mutableStateOf(state.desktopOn) }
    LaunchedEffect(state.desktopOn, state.showDesktopHelp) { shown = state.desktopOn }
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.desktop), Modifier.weight(1f))
        Switch(checked = shown, onCheckedChange = { requested ->
            shown = requested
            actions.setDesktop(requested)
        })
    }
}

@Composable
private fun DesktopDialog(state: PanelState, actions: PanelActions) {
    var computer by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    AlertDialog(
        onDismissRequest = {
            if (computer) computer = false else actions.closeDesktopHelp()
        },
        title = { Text(stringResource(R.string.desktop)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!computer) {
                    Text(stringResource(R.string.desktop_settings_help))
                } else {
                    Text(stringResource(R.string.desktop_usb))
                    Text(ADB_GRANT_COMMAND)
                    Text(stringResource(R.string.desktop_wifi))
                    Text("adb pair ADRESSE:PORT")
                    Text("adb connect ADRESSE:PORT")
                    Text(stringResource(R.string.desktop_then))
                    Text(ADB_GRANT_COMMAND)
                }
                if (state.desktopDenied && !state.canWriteDesktop) Text(stringResource(R.string.desktop_denied))
            }
        },
        confirmButton = {
            TextButton(onClick = actions::recheckDesktop) { Text(stringResource(R.string.desktop_check)) }
        },
        dismissButton = {
            Row {
                if (!computer) {
                    TextButton(onClick = { computer = true }) { Text(stringResource(R.string.desktop_missing)) }
                } else {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(ADB_GRANT_COMMAND)) }) {
                        Text(stringResource(R.string.desktop_copy))
                    }
                }
                TextButton(onClick = actions::closeDesktopHelp) { Text(stringResource(R.string.ok)) }
            }
        },
    )
}

@Composable
private fun OutputPage(state: PanelState, actions: PanelActions) {
    if (state.externals.size > 1) {
        state.externals.forEach { display ->
            val label = "Sortie ${display.id}  ${display.current.width}×${display.current.height}"
            TextButton(
                onClick = { actions.chooseExternal(display.id) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(label) }
        }
    }
    if (state.noOutput) Text(stringResource(R.string.no_output))
    if (state.waiting) Text(stringResource(R.string.choose_output))
    Text(stringResource(R.string.range))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceRange(stringResource(R.string.range_full), state.session.range == ColorRange.FULL) {
            actions.setRange(ColorRange.FULL)
        }
        ChoiceRange(stringResource(R.string.range_limited), state.session.range == ColorRange.LIMITED) {
            actions.setRange(ColorRange.LIMITED)
        }
    }
    if (!state.noOutput && !state.waiting) {
        state.modes.forEach { mode ->
            val selected = sameMode(mode, state.obtained)
            val label = formatMode(mode, 0.0)
            val modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            if (selected) {
                Button(onClick = { actions.requestMode(mode) }, modifier = modifier) { Text(label) }
            } else {
                TextButton(onClick = { actions.requestMode(mode) }, modifier = modifier) { Text(label) }
            }
        }
    }
}

@Composable
private fun ChoiceRange(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) { Text(label) }
    } else {
        TextButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) { Text(label) }
    }
}

private fun sameMode(a: VideoMode, b: VideoMode): Boolean =
    a.width == b.width && a.height == b.height && abs(a.refreshHz - b.refreshHz) <= 0.5f

@Composable
private fun PresetPage(state: PanelState, actions: PanelActions) {
    var selected by rememberSaveable { mutableStateOf("") }
    var confirmReplace by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val known = state.presets.any { it.name == selected }
    OutlinedName(state.presetName, actions::setPresetName)
    Button(
        onClick = {
            if (state.presets.any { it.name == state.presetName }) confirmReplace = true else actions.savePreset()
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) { Text(stringResource(R.string.save)) }
    state.presets.forEach { preset ->
        val modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        if (preset.name == selected) {
            Button(onClick = { selected = preset.name }, modifier = modifier) { Text(preset.name) }
        } else {
            TextButton(onClick = { selected = preset.name }, modifier = modifier) { Text(preset.name) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { if (known) actions.recallPreset(selected) }, enabled = known) {
            Text(stringResource(R.string.recall))
        }
        TextButton(onClick = { if (known) confirmDelete = true }, enabled = known) {
            Text(stringResource(R.string.delete))
        }
    }
    if (confirmReplace) {
        AlertDialog(
            onDismissRequest = { confirmReplace = false },
            text = { Text(stringResource(R.string.replace_preset)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReplace = false
                    actions.savePreset()
                }) { Text(stringResource(R.string.replace)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReplace = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            text = { Text(stringResource(R.string.delete_preset)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    actions.deletePreset(selected)
                    selected = ""
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun OutlinedName(value: String, onChange: (String) -> Unit) {
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.preset)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
    )
}
