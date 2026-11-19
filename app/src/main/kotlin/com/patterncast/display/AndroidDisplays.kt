package com.patterncast.display

import android.view.Display
import com.patterncast.core.display.KnownDisplay
import com.patterncast.core.session.VideoMode

object AndroidDisplays {
    fun classify(display: Display): KnownDisplay {
        val isDefault = display.displayId == Display.DEFAULT_DISPLAY
        val internal = (display.flags and Display.FLAG_PRESENTATION) == 0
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
