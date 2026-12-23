package com.patterncast.core.display

import com.patterncast.core.session.VideoMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoutingTest {
    private val hd = VideoMode(1920, 1080, 60f)
    private fun display(id: Int, default: Boolean, internal: Boolean) =
        KnownDisplay(id, default, internal, hd, listOf(hd))

    @Test
    fun secondInternalDisplayBecomesBottomNotExternal() {
        // The Thor has two INTERNAL displays (main + bottom screen).
        // Even if the Android layer sets FLAG_PRESENTATION on the bottom screen,
        // the routing must receive internal=true for it and put it in bottomId, never in externals.
        val routing = routeDisplays(listOf(display(0, true, true), display(4, false, true)), null)
        assertEquals(4, routing.bottomId)
        assertTrue(routing.externals.isEmpty())
        assertEquals(OutputTarget.Local, routing.target)
    }

    @Test
    fun rotatedPanelSwapsWidthAndHeight() {
        val portrait = VideoMode(1080, 1920, 60f)
        assertEquals(portrait, orientedMode(portrait, 0))
        assertEquals(VideoMode(1920, 1080, 60f), orientedMode(portrait, 1))
        assertEquals(portrait, orientedMode(portrait, 2))
        assertEquals(VideoMode(1920, 1080, 60f), orientedMode(portrait, 3))
    }

    @Test
    fun noExternalUsesLocalAndTwoExternalsWait() {
        val only = routeDisplays(listOf(display(0, true, true), display(4, false, true)), null)
        assertEquals(OutputTarget.Local, only.target)
        val waiting = routeDisplays(
            listOf(display(0, true, true), display(35, false, false), display(36, false, false)),
            null,
        )
        assertEquals(OutputTarget.WaitingForChoice, waiting.target)
        val chosen = routeDisplays(
            listOf(display(0, true, true), display(35, false, false), display(36, false, false)),
            36,
        )
        assertEquals(OutputTarget.External(36), chosen.target)
    }

    @Test
    fun refusedModeKeepsCurrent() {
        val current = VideoMode(1920, 1080, 60f)
        val asked = VideoMode(3840, 2160, 60f)
        assertEquals(current, applyModeResult(current, asked, false, current))
        assertEquals(asked, applyModeResult(current, asked, true, asked))
    }

    @Test
    fun desktopWriteNeedsPermission() {
        val denied = writeDesktopMode(FakeSettings(false), true)
        assertFalse(denied.written)
        assertEquals(ADB_GRANT_COMMAND, denied.adbCommand)
        val allowed = writeDesktopMode(FakeSettings(true), false)
        assertTrue(allowed.written)
        assertEquals(0, allowed.value)
    }

    private class FakeSettings(private val allowed: Boolean) : SecureSettings {
        var stored = 0
        override fun canWrite() = allowed
        override fun get() = stored
        override fun put(value: Int): Boolean {
            if (!allowed) return false
            stored = value
            return true
        }
    }
}
