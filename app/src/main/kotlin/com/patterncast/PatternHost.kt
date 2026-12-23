package com.patterncast.app

import android.app.Activity
import android.app.ActivityOptions
import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.patterncast.core.color.ColorRange
import com.patterncast.core.display.OutputTarget
import com.patterncast.core.display.Routing
import com.patterncast.core.display.applyModeResult
import com.patterncast.core.display.orientedMode
import com.patterncast.core.display.routeDisplays
import com.patterncast.core.display.writeDesktopMode
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.pattern.GridParams
import com.patterncast.core.pattern.LedParams
import com.patterncast.core.pattern.PatternId
import com.patterncast.core.pattern.PatternParams
import com.patterncast.core.pattern.TextParams
import com.patterncast.core.pattern.animated
import com.patterncast.core.pattern.fixed
import com.patterncast.core.player.PatternPlayer
import com.patterncast.core.session.MemoryCodec
import com.patterncast.core.session.SavePresetResult
import com.patterncast.core.session.SessionStore
import com.patterncast.core.session.ThemeChoice
import com.patterncast.core.session.VideoMode
import com.patterncast.display.AndroidDisplays
import com.patterncast.core.text.PanelFonts
import com.patterncast.output.AndroidPanelFont
import com.patterncast.output.FrameBlit
import com.patterncast.settings.SecureDesktopMode
import com.patterncast.ui.ControlPanel
import com.patterncast.ui.ObtainedReadout
import com.patterncast.ui.PanelActions
import com.patterncast.ui.PanelState
import com.patterncast.ui.PatternTheme
import com.patterncast.ui.formatMode
import com.patterncast.ui.patternNameRes
import java.io.File
import java.lang.ref.WeakReference
import kotlin.math.abs

private const val STATE_FILE = "patterncast-state.json"
private const val REPLUG = "Débranchez puis rebranchez le HDMI."

object PatternRuntime : PanelActions {
    val store = SessionStore()
    val player = PatternPlayer()

    init {
        PanelFonts.current = AndroidPanelFont()
    }
    private val codec = MemoryCodec()
    private val tickState = mutableIntStateOf(0)

    var routing: Routing = Routing(null, null, emptyList(), OutputTarget.Local)
    var obtained: VideoMode = VideoMode(0, 0, 0f)
    var revision: Long = 0
    var desktopMessage: String = ""
    private var saveMessage: String = ""
    private var modeMessage: String = ""
    private val mainHandler = Handler(Looper.getMainLooper())
    private var modeCheck: Runnable? = null
    private var desktopOn: Boolean = false
    private var showDesktopHelp: Boolean = false
    private var canWriteDesktop: Boolean = false
    private var desktopDenied: Boolean = false
    private var presetName: String = ""
    private var selectedExternalId: Int? = null
    private var windowFailed: Boolean = false
    private var bitmapFailed: Boolean = false
    var controlsVisible: Boolean = true
        private set

    private var started = false
    private var refreshing = false
    private var launchingControls = false
    private var needsPresent = true
    private var renderedRevision = Long.MIN_VALUE
    private var startNanos = 0L
    private var frameBitmap: Bitmap? = null
    private var presentation: PatternPresentation? = null
    private var localSurface: OutputSurfaceView? = null
    private var previewSurface: PreviewSurface? = null
    private var controlsActivity: ControlsActivity? = null
    private var displayManager: DisplayManager? = null
    private var hostRef: WeakReference<Activity>? = null

    private val frameCallback = object : android.view.Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!started) return
            drawFrame(frameTimeNanos)
            if (started) android.view.Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = dispatchDisplays()
        override fun onDisplayRemoved(displayId: Int) = dispatchDisplays()
        override fun onDisplayChanged(displayId: Int) = dispatchDisplays()
    }

    val controlsAttached: Boolean get() = controlsActivity != null
    val launching: Boolean get() = launchingControls
    val externalLive: Boolean get() = routing.target is OutputTarget.External && !windowFailed

    fun watchTick(): Int = tickState.intValue

    fun onHostStart(activity: Activity) {
        val previous = hostRef?.get()
        hostRef = WeakReference(activity)
        if (started) {
            if (previous !== activity) {
                dismissPresentation()
                needsPresent = true
                refresh(activity)
            }
            return
        }
        started = true
        load(activity)
        startNanos = System.nanoTime()
        desktopOn = SecureDesktopMode(activity).get() == 1
        registerDisplays(activity)
        refresh(activity)
        android.view.Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun onHostStop(activity: Activity) {
        val current = hostRef?.get()
        if (current != null && current !== activity) return
        if (!started) return
        started = false
        android.view.Choreographer.getInstance().removeFrameCallback(frameCallback)
        unregisterDisplays()
        dismissPresentation()
        save(activity)
    }

    fun bindHost(activity: Activity) {
        val current = hostRef?.get()
        if (started && current != null && current !== activity) return
        hostRef = WeakReference(activity)
    }

    fun attachControls(activity: ControlsActivity) {
        controlsActivity = activity
        launchingControls = false
        notifyUi()
    }

    fun detachControls(activity: ControlsActivity) {
        if (controlsActivity === activity) controlsActivity = null
        notifyUi()
    }

    fun showControls() {
        if (controlsVisible) return
        controlsVisible = true
        notifyUi()
    }

    fun hideControls() {
        if (!controlsVisible) return
        controlsVisible = false
        notifyUi()
    }

    fun invalidateFrame() {
        needsPresent = true
    }

    fun bindLocal(view: OutputSurfaceView) {
        localSurface = view
        pushLocalSize()
        needsPresent = true
    }

    fun unbindLocal(view: OutputSurfaceView) {
        if (localSurface === view) localSurface = null
    }

    fun bindPreview(view: PreviewSurface) {
        previewSurface = view
        needsPresent = true
    }

    fun unbindPreview(view: PreviewSurface) {
        if (previewSurface === view) previewSurface = null
    }

    fun panelState(): PanelState {
        val external = externalLive
        val waiting = routing.target is OutputTarget.WaitingForChoice
        val modes = if (external) {
            val id = (routing.target as OutputTarget.External).id
            routing.externals.firstOrNull { it.id == id }?.modes.orEmpty()
                .distinctBy { Triple(it.width, it.height, it.refreshHz) }
        } else {
            emptyList()
        }
        val buffer = store.buffer
        val sizeMismatch = buffer == null || buffer.width != obtained.width || buffer.height != obtained.height
        return PanelState(
            session = store.session,
            presets = store.presets,
            modes = modes,
            obtained = obtained,
            noOutput = !external && !waiting,
            waiting = waiting,
            externals = routing.externals,
            desktopOn = desktopOn,
            desktopMessage = desktopMessage,
            saveMessage = saveMessage,
            modeMessage = modeMessage,
            allocationFailed = (store.resizeFailed && sizeMismatch) || bitmapFailed,
            presetName = presetName,
            outputWidth = obtained.width,
            outputHeight = obtained.height,
            showDesktopHelp = showDesktopHelp,
            canWriteDesktop = canWriteDesktop,
            desktopDenied = desktopDenied,
        )
    }

    override fun openPattern(id: PatternId, animatedGrid: Boolean) {
        val current = store.session.params
        if (id == PatternId.GRID && current is GridParams) {
            store.replaceParams(if (animatedGrid) current.animated() else current.fixed())
        } else {
            store.select(id, obtained.width, obtained.height)
            if (id == PatternId.LED) store.replaceParams(store.session.led)
            if (id == PatternId.GRID && animatedGrid) {
                val created = store.session.params as GridParams
                store.replaceParams(created.animated())
            }
        }
        touch()
    }

    override fun replaceParams(params: PatternParams) {
        store.replaceParams(params)
        touch()
    }

    override fun setRange(range: ColorRange) {
        store.setRange(range)
        touch()
    }

    override fun setLed(params: LedParams) {
        store.setLed(params)
        touch()
    }

    override fun setShowText(enabled: Boolean) {
        store.setShowText(enabled)
        touch()
    }

    override fun setText(params: TextParams) {
        store.setText(params)
        touch()
    }

    override fun setPreview(enabled: Boolean) {
        store.setPreview(enabled)
        needsPresent = true
        notifyUi()
    }

    override fun setBottom(enabled: Boolean) {
        store.setBottomScreen(enabled)
        context()?.let { syncBottom(it) }
        notifyUi()
    }

    override fun setDesktop(enabled: Boolean) {
        val activity = context() ?: return
        val before = snap()
        val settings = SecureDesktopMode(activity)
        val result = writeDesktopMode(settings, enabled)
        canWriteDesktop = settings.canWrite()
        if (!result.written) {
            showDesktopHelp = true
            desktopDenied = false
            desktopMessage = ""
        } else {
            showDesktopHelp = false
            refresh(activity)
            desktopMessage = if (snap() == before) REPLUG else ""
        }
        desktopOn = settings.get() == 1
        notifyUi()
    }

    override fun setTheme(theme: ThemeChoice) {
        store.setTheme(theme)
        notifyUi()
    }

    override fun recheckDesktop() {
        val activity = context() ?: return
        val settings = SecureDesktopMode(activity)
        canWriteDesktop = settings.canWrite()
        desktopOn = settings.get() == 1
        if (showDesktopHelp && canWriteDesktop) {
            showDesktopHelp = false
            desktopDenied = false
        } else if (showDesktopHelp) {
            desktopDenied = true
        }
        notifyUi()
    }

    override fun closeDesktopHelp() {
        showDesktopHelp = false
        desktopDenied = false
        notifyUi()
    }

    override fun dismissNotices() {
        saveMessage = ""
        desktopMessage = ""
        modeMessage = ""
        notifyUi()
    }

    override fun exitApp() {
        controlsActivity?.finish()
        hostRef?.get()?.finish()
    }

    override fun requestMode(mode: VideoMode) {
        store.setRequestedMode(mode)
        modeMessage = ""
        touch()
        context()?.let { refresh(it) }
        scheduleModeCheck()
    }

    override fun setPresetName(name: String) {
        presetName = name
        notifyUi()
    }

    override fun savePreset() {
        saveMessage = when (store.save(presetName)) {
            SavePresetResult.EmptyName -> "Nom vide."
            SavePresetResult.Failed -> "Enregistrement impossible."
            is SavePresetResult.Saved -> ""
        }
        notifyUi()
    }

    override fun recallPreset(name: String) {
        if (!store.recall(name)) return
        touch()
        context()?.let { refresh(it) }
    }

    override fun deletePreset(name: String) {
        store.delete(name)
        notifyUi()
    }

    override fun chooseExternal(id: Int) {
        selectedExternalId = id
        context()?.let { refresh(it) }
    }

    private fun touch() {
        revision++
        needsPresent = true
        notifyUi()
    }

    private fun notifyUi() {
        tickState.intValue = tickState.intValue + 1
    }

    private fun context(): Activity? {
        val host = hostRef?.get()
        if (host != null && !host.isFinishing) return host
        val controls = controlsActivity
        if (controls != null && !controls.isFinishing) return controls
        return null
    }

    private fun load(activity: Activity) {
        val file = File(activity.filesDir, STATE_FILE)
        if (!file.isFile) return
        val before = store.session
        val beforePresets = store.presets
        try {
            val decoded = codec.decode(file.readText())
            store.restore(decoded.first, decoded.second)
            if (store.session != before || store.presets != beforePresets) {
                revision++
                needsPresent = true
            }
        } catch (_: Exception) {
        }
    }

    private fun save(activity: Activity) {
        try {
            File(activity.filesDir, STATE_FILE).writeText(codec.encode(store.session, store.presets))
        } catch (_: Exception) {
        }
    }

    private fun registerDisplays(activity: Activity) {
        val manager = activity.getSystemService(DisplayManager::class.java) ?: return
        displayManager = manager
        manager.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
    }

    private fun unregisterDisplays() {
        displayManager?.unregisterDisplayListener(displayListener)
        displayManager = null
    }

    private fun dispatchDisplays() {
        val activity = hostRef?.get() ?: return
        refresh(activity)
    }

    private fun refresh(activity: Activity) {
        if (refreshing) return
        refreshing = true
        try {
            hostRef = WeakReference(activity)
            val before = snap()
            val manager = activity.getSystemService(DisplayManager::class.java) ?: return
            routing = routeDisplays(manager.displays.map { AndroidDisplays.classify(it) }, selectedExternalId)
            desktopOn = SecureDesktopMode(activity).get() == 1
            if (desktopMessage == REPLUG && snap() != before) desktopMessage = ""
            when (val target = routing.target) {
                is OutputTarget.External -> {
                    val display = manager.getDisplay(target.id)
                    if (display == null || !ensurePresentation(activity, display)) {
                        windowFailed = true
                        dismissPresentation()
                        settlePrimary(manager)
                    } else {
                        windowFailed = false
                        settle(display, local = false)
                    }
                }
                OutputTarget.Local -> {
                    windowFailed = false
                    dismissPresentation()
                    settlePrimary(manager)
                }
                OutputTarget.WaitingForChoice -> {
                    windowFailed = false
                    dismissPresentation()
                }
            }
            syncBottom(activity)
            notifyUi()
        } finally {
            refreshing = false
        }
    }

    private fun settlePrimary(manager: DisplayManager) {
        val display = manager.getDisplay(routing.primaryId ?: Display.DEFAULT_DISPLAY) ?: return
        settle(display, local = true)
    }

    private fun settle(display: Display, local: Boolean) {
        val native = AndroidDisplays.videoMode(display.mode)
        val reported = if (local) orientedMode(native, display.rotation) else native
        val requested = store.session.requestedMode
        val accepted = requested != null && matches(reported, requested)
        if (accepted) {
            modeCheck?.let { mainHandler.removeCallbacks(it) }
            modeMessage = ""
        }
        obtained = if (local || requested == null) {
            reported
        } else {
            val baseline = if (obtained.width > 0 && obtained.height > 0) obtained else reported
            applyModeResult(baseline, requested, accepted, reported)
        }
        resizeTo(obtained)
        if (local) {
            pushLocalSize()
        } else {
            val modeId = if (requested != null) findModeId(display, requested) else 0
            presentation?.let { applyModeToWindow(it, display, modeId) }
        }
    }

    private fun resizeTo(mode: VideoMode) {
        if (mode.width <= 0 || mode.height <= 0) return
        val existing = store.buffer
        if (existing != null && existing.width == mode.width && existing.height == mode.height) return
        store.resize({ width, height -> FrameBuffer(width, height) }, mode)
        if (!store.resizeFailed) {
            revision++
            needsPresent = true
        }
    }

    private fun pushLocalSize() {
        if (obtained.width > 0 && obtained.height > 0) {
            localSurface?.holder?.setFixedSize(obtained.width, obtained.height)
        }
    }

    private fun ensurePresentation(activity: Activity, display: Display): Boolean {
        val requested = store.session.requestedMode
        val modeId = if (requested != null) findModeId(display, requested) else 0
        val existing = presentation
        if (existing != null && existing.display.displayId == display.displayId) {
            applyModeToWindow(existing, display, modeId)
            return true
        }
        dismissPresentation()
        val created = PatternPresentation(activity, display)
        created.pendingModeId = modeId
        return try {
            created.show()
            presentation = created
            applyModeToWindow(created, display, modeId)
            needsPresent = true
            true
        } catch (_: Throwable) {
            try {
                created.dismiss()
            } catch (_: Throwable) {
            }
            presentation = null
            false
        }
    }

    private fun applyModeToWindow(windowHost: PatternPresentation, display: Display, modeId: Int) {
        val window = windowHost.window
        if (window != null && modeId != 0 && window.attributes.preferredDisplayModeId != modeId) {
            val attributes = window.attributes
            attributes.preferredDisplayModeId = modeId
            window.attributes = attributes
        }
        val mode = display.mode
        windowHost.surface.holder.setFixedSize(mode.physicalWidth, mode.physicalHeight)
    }

    private fun dismissPresentation() {
        val current = presentation ?: return
        presentation = null
        try {
            current.dismiss()
        } catch (_: Throwable) {
        }
    }

    private fun syncBottom(activity: Activity) {
        val bottomId = routing.bottomId
        if (!store.session.bottomScreenEnabled || bottomId == null) {
            launchingControls = false
            val current = controlsActivity
            if (current != null && !current.isFinishing) current.finish()
            return
        }
        val current = controlsActivity
        if (current != null && !current.isFinishing) return
        if (launchingControls) return
        launchingControls = true
        try {
            val options = ActivityOptions.makeBasic().setLaunchDisplayId(bottomId)
            val intent = Intent(activity, ControlsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
            activity.startActivity(intent, options.toBundle())
        } catch (_: Throwable) {
            launchingControls = false
        }
    }

    private fun drawFrame(nowNanos: Long) {
        if (routing.target is OutputTarget.WaitingForChoice && !windowFailed) return
        val buffer = store.buffer ?: return
        val params = store.session.params
        val animated = player.animated(params)
        if (animated || frameBitmap == null || renderedRevision != revision) {
            val time = if (animated) (nowNanos - startNanos) / 1_000_000_000.0 else 0.0
            val text = if (store.session.showText) store.session.text else null
            player.render(buffer, params, store.session.range, time, text)
            renderedRevision = revision
            try {
                frameBitmap = FrameBlit.bitmapFrom(buffer, frameBitmap)
                bitmapFailed = false
            } catch (_: OutOfMemoryError) {
                bitmapFailed = frameBitmap == null
                notifyUi()
            }
            needsPresent = true
        }
        if (!animated && !needsPresent) return
        val bitmap = frameBitmap ?: return
        val onPrimary = routing.target is OutputTarget.Local || windowFailed
        val outputOk = if (onPrimary) localSurface?.blit(bitmap) == true else presentation?.blit(bitmap) == true
        val previewOk = if (!previewWanted()) true else previewSurface?.blit(bitmap) == true
        if (outputOk && previewOk) needsPresent = false
    }

    private fun previewWanted(): Boolean =
        externalLive && store.session.previewEnabled && previewSurface != null

    private fun findModeId(display: Display, requested: VideoMode): Int {
        val match = display.supportedModes.firstOrNull { mode ->
            mode.physicalWidth == requested.width &&
                mode.physicalHeight == requested.height &&
                abs(mode.refreshRate - requested.refreshHz) <= 0.5f
        }
        return match?.modeId ?: 0
    }

    private fun scheduleModeCheck() {
        modeCheck?.let { mainHandler.removeCallbacks(it) }
        val check = Runnable {
            val requested = store.session.requestedMode ?: return@Runnable
            if (!matches(obtained, requested) && modeMessage.isEmpty()) {
                modeMessage = "Mode refusé. La sortie est restée en ${formatMode(obtained, 0.0)}."
                notifyUi()
            }
        }
        modeCheck = check
        mainHandler.postDelayed(check, 700)
    }

    private fun matches(reported: VideoMode, requested: VideoMode): Boolean =
        reported.width == requested.width &&
            reported.height == requested.height &&
            abs(reported.refreshHz - requested.refreshHz) <= 0.5f

    private fun snap(): OutputSnap = OutputSnap(
        target = routing.target.toString(),
        externals = routing.externals.map { "${it.id}:${it.current.width}x${it.current.height}@${it.current.refreshHz}" },
    )

    private data class OutputSnap(val target: String, val externals: List<String>)
}

class PatternPresentation(context: Context, display: Display) : Presentation(context, display) {
    var pendingModeId: Int = 0
    val surface = OutputSurfaceView(context)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val current = window
        current?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (current != null && pendingModeId != 0) {
            val attributes = current.attributes
            attributes.preferredDisplayModeId = pendingModeId
            current.attributes = attributes
        }
        setContentView(
            surface,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
    }

    fun blit(bitmap: Bitmap): Boolean = surface.blit(bitmap)
}

class OutputSurfaceView(context: Context) : SurfaceView(context) {
    init {
        holder.setFormat(android.graphics.PixelFormat.RGBA_8888)
        holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) = PatternRuntime.invalidateFrame()
            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) =
                PatternRuntime.invalidateFrame()
            override fun surfaceDestroyed(holder: SurfaceHolder) = Unit
        })
    }

    fun blit(bitmap: Bitmap, shiftLeft: Int = 0): Boolean {
        val canvas = holder.lockCanvas() ?: return false
        return try {
            FrameBlit.draw(canvas, bitmap, shiftLeft)
            true
        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
    }
}

class PreviewSurface(context: Context) : SurfaceView(context) {
    private var fixedWidth = 0
    private var fixedHeight = 0

    init {
        holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) = PatternRuntime.invalidateFrame()
            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) =
                PatternRuntime.invalidateFrame()
            override fun surfaceDestroyed(holder: SurfaceHolder) = Unit
        })
    }

    fun blit(source: Bitmap): Boolean {
        val targetWidth = width
        val targetHeight = height
        if (targetWidth <= 0 || targetHeight <= 0) return false
        if (targetWidth != fixedWidth || targetHeight != fixedHeight) {
            holder.setFixedSize(targetWidth, targetHeight)
            fixedWidth = targetWidth
            fixedHeight = targetHeight
        }
        val canvas = try {
            holder.lockHardwareCanvas()
        } catch (_: Throwable) {
            holder.lockCanvas()
        } ?: return false
        try {
            FrameBlit.drawScaled(canvas, source)
        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
        return true
    }
}

@Composable
fun PatternHost() {
    val activity = LocalContext.current as ComponentActivity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> PatternRuntime.onHostStart(activity)
                Lifecycle.Event.ON_STOP -> PatternRuntime.onHostStop(activity)
                else -> Unit
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }
    SideEffect { PatternRuntime.bindHost(activity) }
    LivePatternTheme {
        HostScreen()
    }
}

@Composable
private fun LivePatternTheme(content: @Composable () -> Unit) {
    PatternRuntime.watchTick()
    PatternTheme(PatternRuntime.panelState().session.theme, content)
}

@Composable
private fun HostScreen() {
    PatternRuntime.watchTick() // lire le tick pour s'abonner aux mises à jour UI
    val panel = PatternRuntime.panelState()
    val session = panel.session
    val bottomWanted = session.bottomScreenEnabled && PatternRuntime.routing.bottomId != null
    val controlsOnBottom = bottomWanted && (PatternRuntime.controlsAttached || PatternRuntime.launching)
    val external = PatternRuntime.externalLive
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            panel.waiting && controlsOnBottom -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.choose_output), color = Color.White, fontSize = 28.sp)
                }
            }
            panel.waiting -> PanelBox()
            external && controlsOnBottom -> PrimaryInfo(session.previewEnabled, session.active, panel.obtained)
            external -> SingleScreen { PrimaryInfo(session.previewEnabled, session.active, panel.obtained) }
            controlsOnBottom -> OutputSurface(panel.obtained)
            else -> SingleScreen { OutputSurface(panel.obtained) }
        }
    }
}

@Composable
private fun PanelBox() {
    ControlPanel(
        state = PatternRuntime.panelState(),
        actions = PatternRuntime,
        actualHz = { PatternRuntime.player.actualHz },
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun PrimaryInfo(preview: Boolean, patternId: PatternId, obtained: VideoMode) {
    if (preview) {
        AndroidView(
            factory = { context -> PreviewSurface(context).also { PatternRuntime.bindPreview(it) } },
            modifier = Modifier.fillMaxSize(),
            onRelease = { PatternRuntime.unbindPreview(it) },
        )
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(patternNameRes(patternId)), color = Color.White, fontSize = 36.sp)
                ObtainedReadout(obtained, { PatternRuntime.player.actualHz }, Color.White)
            }
        }
    }
}

@Composable
private fun OutputSurface(mode: VideoMode) {
    // Exact pixel size, anchored top left: a smaller window (keyboard, bars) crops the picture
    // instead of stretching it.
    val exact = if (mode.width > 0 && mode.height > 0) {
        with(LocalDensity.current) {
            Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .size(mode.width.toDp(), mode.height.toDp())
        }
    } else {
        Modifier
    }
    AndroidView(
        factory = { context -> OutputSurfaceView(context).also { PatternRuntime.bindLocal(it) } },
        modifier = Modifier.fillMaxSize().then(exact),
        onRelease = { PatternRuntime.unbindLocal(it) },
    )
}

@Composable
private fun SingleScreen(picture: @Composable () -> Unit) {
    val menuOpen = PatternRuntime.controlsVisible
    var buttonVisible by remember { mutableStateOf(false) }
    var buttonTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(buttonTick, menuOpen) {
        if (menuOpen || !buttonVisible) return@LaunchedEffect
        delay(3_000)
        buttonVisible = false
    }
    Box(Modifier.fillMaxSize()) {
        picture()
        AnimatedVisibility(
            visible = menuOpen,
            modifier = Modifier.align(Alignment.CenterStart).zIndex(1f).fillMaxHeight().fillMaxWidth(0.5f),
            enter = slideInHorizontally(tween(250)) { -it },
            exit = slideOutHorizontally(tween(250)) { -it },
        ) {
            PanelBox()
        }
        if (menuOpen) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .zIndex(2f)
                    .fillMaxHeight()
                    .fillMaxWidth(0.5f)
                    .quietClick { PatternRuntime.hideControls() },
            )
        } else {
            Box(
                Modifier.fillMaxSize().zIndex(2f).quietClick {
                    buttonVisible = true
                    buttonTick++
                },
            )
        }
        if (!menuOpen && buttonVisible) {
            IconButton(
                onClick = {
                    buttonVisible = false
                    PatternRuntime.showControls()
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(3f)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.72f), CircleShape),
            ) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.menu_settings),
                    tint = Color.White,
                )
            }
        }
    }
}

@Composable
private fun Modifier.quietClick(onClick: () -> Unit): Modifier = clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null,
    onClick = onClick,
)

class ControlsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PatternRuntime.attachControls(this)
        setContent {
            LivePatternTheme {
                ControlPanel(
                    state = PatternRuntime.panelState(),
                    actions = PatternRuntime,
                    actualHz = { PatternRuntime.player.actualHz },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    override fun onDestroy() {
        PatternRuntime.detachControls(this)
        super.onDestroy()
    }
}
