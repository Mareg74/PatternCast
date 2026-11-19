package com.patterncast.display

import android.hardware.display.DeviceProductInfo
import android.view.Display
import com.patterncast.core.display.KnownDisplay
import com.patterncast.core.session.VideoMode

object AndroidDisplays {
    fun classify(display: Display): KnownDisplay {
        val isDefault = display.displayId == Display.DEFAULT_DISPLAY
        // Use DeviceProductInfo.connectionToSinkType to distinguish built-in screens
        // (main + Thor bottom screen, both report CONNECTION_TO_SINK_UNKNOWN = 0) from
        // externally-connected outputs (HDMI = CONNECTION_TO_SINK_DIRECT = 2).
        // FLAG_PRESENTATION is set on the Thor's bottom screen AND on HDMI, so it
        // cannot reliably distinguish the two.
        val sinkType = display.deviceProductInfo?.connectionToSinkType
        val internal = sinkType == null
            || sinkType == DeviceProductInfo.CONNECTION_TO_SINK_UNKNOWN
            || sinkType == DeviceProductInfo.CONNECTION_TO_SINK_BUILT_IN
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
