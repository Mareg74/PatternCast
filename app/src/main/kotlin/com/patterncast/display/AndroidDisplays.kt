package com.patterncast.display

import android.hardware.display.DeviceProductInfo
import android.os.Build
import android.view.Display
import com.patterncast.core.display.KnownDisplay
import com.patterncast.core.session.VideoMode

object AndroidDisplays {
    fun classify(display: Display): KnownDisplay {
        val isDefault = display.displayId == Display.DEFAULT_DISPLAY
        val internal = if (Build.VERSION.SDK_INT >= 31) {
            // API 31+: DeviceProductInfo.connectionToSinkType distinguishes built-in screens
            // (main + Thor bottom screen → CONNECTION_TO_SINK_UNKNOWN = 0) from external outputs
            // (HDMI → CONNECTION_TO_SINK_DIRECT = 2). FLAG_PRESENTATION fires on the Thor bottom
            // screen too, so it cannot be used alone.
            val sinkType = display.deviceProductInfo?.connectionToSinkType
            sinkType == null
                || sinkType == DeviceProductInfo.CONNECTION_TO_SINK_UNKNOWN
                || sinkType == DeviceProductInfo.CONNECTION_TO_SINK_BUILT_IN
        } else {
            // API 26–30: DeviceProductInfo is unavailable. Display.getType() exists since API 17
            // but is @hide in the public SDK, so access it via reflection.
            // TYPE_EXTERNAL = 2, TYPE_WIFI = 3 → external; all other types → internal.
            // FLAG_PRESENTATION alone is NOT used here — it fires on Thor secondary screens too.
            val type = try {
                Display::class.java.getMethod("getType").invoke(display) as? Int ?: -1
            } catch (_: Exception) {
                -1 // reflection unavailable — treat as internal (safe default)
            }
            type != 2 && type != 3 // not TYPE_EXTERNAL and not TYPE_WIFI
        }
        return KnownDisplay(
            id = display.displayId,
            isDefault = isDefault,
            internal = internal,
            current = videoMode(display.mode),
            modes = display.supportedModes.map { videoMode(it) },
        )
    }

    fun videoMode(mode: Display.Mode): VideoMode =
        VideoMode(mode.physicalWidth, mode.physicalHeight, mode.refreshRate)
}
