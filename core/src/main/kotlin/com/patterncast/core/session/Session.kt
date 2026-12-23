package com.patterncast.core.session

import com.patterncast.core.color.BLACK
import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.WHITE
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.pattern.CheckerParams
import com.patterncast.core.pattern.LedParams
import com.patterncast.core.pattern.PatternId
import com.patterncast.core.pattern.PatternParams
import com.patterncast.core.pattern.SolidChoice
import com.patterncast.core.pattern.SolidParams
import com.patterncast.core.pattern.TextParams
import com.patterncast.core.pattern.defaultParams
import com.patterncast.core.pattern.defaultText
import com.patterncast.core.pattern.sanitizeLed
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class VideoMode(val width: Int, val height: Int, val refreshHz: Float)

@Serializable
enum class ThemeChoice { SYSTEM, DARK, LIGHT }

@Serializable
data class Session(
    val active: PatternId,
    val params: PatternParams,
    val led: LedParams,
    val range: ColorRange,
    val requestedMode: VideoMode?,
    val previewEnabled: Boolean,
    val bottomScreenEnabled: Boolean,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val showText: Boolean = true,
    val text: TextParams = defaultText(),
)

@Serializable
data class Preset(
    val name: String,
    val active: PatternId,
    val params: PatternParams,
    val led: LedParams,
    val range: ColorRange,
    val requestedMode: VideoMode?,
    val showText: Boolean = true,
    val text: TextParams = defaultText(),
)

sealed interface SavePresetResult {
    data object EmptyName : SavePresetResult
    data object Failed : SavePresetResult
    data class Saved(val presets: List<Preset>) : SavePresetResult
}

fun interface BufferAllocator {
    fun allocate(width: Int, height: Int): FrameBuffer
}

class SessionStore {
    var session: Session = initialSession()
        private set

    var presets: List<Preset> = emptyList()
        private set

    var buffer: FrameBuffer? = null
        private set

    var resizeFailed: Boolean = false
        private set

    fun save(name: String): SavePresetResult {
        if (name.isBlank()) return SavePresetResult.EmptyName
        val preset = try {
            Preset(
                name = name,
                active = session.active,
                params = session.params,
                led = session.led,
                range = session.range,
                requestedMode = session.requestedMode,
                showText = session.showText,
                text = session.text,
            )
        } catch (error: Exception) {
            return SavePresetResult.Failed
        }
        val index = presets.indexOfFirst { it.name == name }
        presets = if (index >= 0) {
            presets.mapIndexed { i, existing -> if (i == index) preset else existing }
        } else {
            presets + preset
        }
        return SavePresetResult.Saved(presets)
    }

    fun recall(name: String): Boolean {
        val preset = presets.find { it.name == name } ?: return false
        session = session.copy(
            active = preset.active,
            params = preset.params,
            led = preset.led,
            range = preset.range,
            requestedMode = preset.requestedMode,
            showText = preset.showText,
            text = preset.text,
        ).withoutTextPattern()
        return true
    }

    fun delete(name: String) {
        presets = presets.filterNot { it.name == name }
    }

    fun restore(session: Session, presets: List<Preset>) {
        this.session = session.withoutTextPattern()
        this.presets = presets.map { it.withoutTextPattern() }
    }

    fun setShowText(enabled: Boolean) {
        session = session.copy(showText = enabled)
    }

    fun setText(text: TextParams) {
        session = session.copy(text = text)
    }

    fun replaceParams(params: PatternParams) {
        session = session.copy(params = params)
        if (params is LedParams) session = session.copy(led = params)
    }

    fun select(id: PatternId, width: Int, height: Int) {
        if (id == PatternId.TEXT) return
        session = session.copy(
            active = id,
            params = defaultParams(id, width, height, session.range),
        )
    }

    fun setRange(range: ColorRange) {
        val current = session.params
        val params = if (current is CheckerParams && !current.colorsCustom) {
            current.copy(colorA = BLACK.map(range), colorB = WHITE.map(range))
        } else {
            current
        }
        session = session.copy(range = range, params = params)
    }

    fun setLed(incoming: LedParams) {
        val sanitized = sanitizeLed(session.led, incoming)
        val params = if (session.params is LedParams) sanitized else session.params
        session = session.copy(led = sanitized, params = params)
    }

    fun setPreview(enabled: Boolean) {
        session = session.copy(previewEnabled = enabled)
    }

    fun setBottomScreen(enabled: Boolean) {
        session = session.copy(bottomScreenEnabled = enabled)
    }

    fun setTheme(theme: ThemeChoice) {
        session = session.copy(theme = theme)
    }

    fun setRequestedMode(mode: VideoMode?) {
        session = session.copy(requestedMode = mode)
    }

    fun resize(allocator: BufferAllocator, mode: VideoMode) {
        val allocated = try {
            allocator.allocate(mode.width, mode.height)
        } catch (error: Throwable) {
            resizeFailed = true
            return
        }
        buffer = allocated
        resizeFailed = false
    }

    private fun initialSession(): Session {
        val range = ColorRange.FULL
        return Session(
            active = PatternId.SOLID,
            params = defaultParams(PatternId.SOLID, 0, 0, range),
            led = defaultParams(PatternId.LED, 0, 0, range) as LedParams,
            range = range,
            requestedMode = null,
            previewEnabled = true,
            bottomScreenEnabled = true,
        )
    }
}

class MemoryCodec {
    private val format = Json

    fun encode(session: Session, presets: List<Preset>): String =
        format.encodeToString(MemoryFile.serializer(), MemoryFile(session, presets))

    fun decode(json: String): Pair<Session, List<Preset>> {
        val stored = try {
            format.decodeFromString(MemoryFile.serializer(), json)
        } catch (error: Exception) {
            throw IllegalArgumentException(error)
        }
        return stored.session to stored.presets
    }
}

@Serializable
private data class MemoryFile(
    val session: Session,
    val presets: List<Preset>,
)

private fun Session.withoutTextPattern(): Session {
    if (active != PatternId.TEXT && params !is TextParams) return this
    val overlay = params as? TextParams ?: text
    return copy(
        active = PatternId.SOLID,
        params = SolidParams(SolidChoice.BLACK, BLACK),
        showText = true,
        text = overlay,
    )
}

private fun Preset.withoutTextPattern(): Preset {
    if (active != PatternId.TEXT && params !is TextParams) return this
    val overlay = params as? TextParams ?: text
    return copy(
        active = PatternId.SOLID,
        params = SolidParams(SolidChoice.BLACK, BLACK),
        showText = true,
        text = overlay,
    )
}
