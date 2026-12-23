package com.patterncast.core.display

import com.patterncast.core.session.VideoMode

data class KnownDisplay(
    val id: Int,
    val isDefault: Boolean,
    val internal: Boolean,
    val current: VideoMode,
    val modes: List<VideoMode>,
)

sealed interface OutputTarget {
    data object Local : OutputTarget
    data class External(val id: Int) : OutputTarget
    data object WaitingForChoice : OutputTarget
}

data class Routing(
    val primaryId: Int?,
    val bottomId: Int?,
    val externals: List<KnownDisplay>,
    val target: OutputTarget,
)

fun routeDisplays(displays: List<KnownDisplay>, selectedExternalId: Int?): Routing {
    val primaryId = displays.firstOrNull { it.isDefault }?.id
    val bottomId = displays.firstOrNull { it.internal && it.id != primaryId }?.id
    val reservedIds = setOfNotNull(primaryId, bottomId)
    val externals = displays.filter { it.id !in reservedIds }
    val target = when {
        externals.size == 1 -> OutputTarget.External(externals.first().id)
        externals.isEmpty() -> OutputTarget.Local
        selectedExternalId != null && externals.any { it.id == selectedExternalId } ->
            OutputTarget.External(selectedExternalId)
        else -> OutputTarget.WaitingForChoice
    }
    return Routing(primaryId, bottomId, externals, target)
}

/**
 * Android reports a panel's mode in its native orientation (the Thor's is 1080×1920 portrait).
 * Returns the mode as it is seen on screen, given the rotation in quarter turns.
 */
fun orientedMode(mode: VideoMode, quarterTurns: Int): VideoMode =
    if (quarterTurns % 2 == 0) mode else mode.copy(width = mode.height, height = mode.width)

interface SecureSettings {
    fun canWrite(): Boolean
    fun get(): Int
    fun put(value: Int): Boolean
}

data class DesktopWrite(val written: Boolean, val value: Int?, val adbCommand: String?)

const val ADB_GRANT_COMMAND =
    "adb shell pm grant com.patterncast.app android.permission.WRITE_SECURE_SETTINGS"

fun applyModeResult(
    current: VideoMode,
    requested: VideoMode,
    accepted: Boolean,
    reported: VideoMode,
): VideoMode = if (accepted) reported else current

fun writeDesktopMode(settings: SecureSettings, enabled: Boolean): DesktopWrite {
    val next = if (enabled) 1 else 0
    if (!settings.canWrite() || !settings.put(next)) {
        return DesktopWrite(false, settings.get(), ADB_GRANT_COMMAND)
    }
    return DesktopWrite(true, next, null)
}
