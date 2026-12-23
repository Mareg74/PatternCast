package com.patterncast.core.session

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.pattern.Anchor
import com.patterncast.core.pattern.CheckerParams
import com.patterncast.core.pattern.LedParams
import com.patterncast.core.pattern.PatternId
import com.patterncast.core.pattern.SolidParams
import com.patterncast.core.pattern.TextParams
import com.patterncast.core.pattern.defaultParams
import com.patterncast.core.pattern.defaultText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SessionTest {
    @Test
    fun presetRoundTripOmitsDesktopAndReplacesSameName() {
        val store = SessionStore()
        assertIs<SavePresetResult.EmptyName>(store.save("   "))
        store.save("Mur")
        store.save("Mur")
        assertEquals(1, store.presets.size)
        val json = MemoryCodec().encode(store.session, store.presets)
        assertFalse(json.contains("desktop"))
        assertEquals("Mur", MemoryCodec().decode(json).second.single().name)
    }

    @Test
    fun untouchedCheckerFollowsRange() {
        val store = SessionStore()
        store.select(PatternId.CHECKER, 32, 32)
        store.setRange(ColorRange.LIMITED)
        val checker = store.session.params as CheckerParams
        assertEquals(Rgb(16, 16, 16), checker.colorA)
        assertEquals(Rgb(235, 235, 235), checker.colorB)
    }

    @Test
    fun defaultOverlayTextIsMagentaOnBlack() {
        val text = defaultText()
        assertEquals("PATTERNCAST\nDEV BY MAREG74", text.text)
        assertEquals(48, text.sizePx)
        assertEquals(Rgb(255, 0, 255), text.foreground)
        assertTrue(text.plate)
        assertEquals(Rgb(0, 0, 0), text.plateColor)
        assertEquals(Anchor.CENTER, text.anchor)
        assertTrue(text.plateSpaces)
    }

    @Test
    fun presetKeepsTheTextOverlay() {
        val store = SessionStore()
        val custom = TextParams("Mur", 12, Rgb(0, 255, 0), false, Rgb(0, 0, 0), Anchor.TOP_LEFT, 4)
        store.setShowText(false)
        store.setText(custom)
        store.save("Mur")
        store.setShowText(true)
        store.setText(defaultText())
        assertTrue(store.recall("Mur"))
        assertFalse(store.session.showText)
        assertEquals(custom, store.session.text)
    }

    fun savedTextPatternBecomesAnOverlay() {
        val text = TextParams("ABC", 10, Rgb(255, 255, 255), false, Rgb(0, 0, 0), Anchor.CENTER, 0)
        val session = Session(
            active = PatternId.TEXT,
            params = text,
            led = defaultParams(PatternId.LED, 0, 0, ColorRange.FULL) as LedParams,
            range = ColorRange.FULL,
            requestedMode = null,
            previewEnabled = true,
            bottomScreenEnabled = true,
            showText = false,
        )
        val store = SessionStore()
        store.restore(session, emptyList())
        assertEquals(PatternId.SOLID, store.session.active)
        assertIs<SolidParams>(store.session.params)
        assertTrue(store.session.showText)
        assertEquals("ABC", store.session.text.text)
    }

    fun failedAllocationKeepsPreviousBuffer() {
        val store = SessionStore()
        store.resize({ w, h -> FrameBuffer(w, h) }, VideoMode(2, 2, 60f))
        store.resize({ _, _ -> throw OutOfMemoryError("test") }, VideoMode(8, 8, 60f))
        assertTrue(store.resizeFailed)
        assertEquals(2, store.buffer?.width)
    }
}
