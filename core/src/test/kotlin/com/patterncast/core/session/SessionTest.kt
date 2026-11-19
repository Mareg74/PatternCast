package com.patterncast.core.session

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.pattern.CheckerParams
import com.patterncast.core.pattern.PatternId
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
    fun failedAllocationKeepsPreviousBuffer() {
        val store = SessionStore()
        store.resize({ w, h -> FrameBuffer(w, h) }, VideoMode(2, 2, 60f))
        store.resize({ _, _ -> throw OutOfMemoryError("test") }, VideoMode(8, 8, 60f))
        assertTrue(store.resizeFailed)
        assertEquals(2, store.buffer?.width)
    }
}
