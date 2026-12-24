package com.patterncast.core.text

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BitmapFontTest {
    private val ascii = (' '..'~').toList()
    private val french = "àâäçéèêëîïôöùûüÿœæÀÂÄÇÉÈÊËÎÏÔÖÙÛÜŸŒÆ«»°€…–—×·©".toList()

    @Test
    fun everyKeyboardAndFrenchCharacterHasItsOwnGlyph() {
        val glyphs = (ascii + french).associateWith { glyphRows(it).toList() }
        val solid = List(8) { 0xFF }
        assertEquals(emptyList(), glyphs.filterValues { it == solid || it.size != 8 }.keys.toList())
        val shared = glyphs.entries.groupBy({ it.value }, { it.key }).values.filter { it.size > 1 }
        assertEquals(emptyList(), shared)
    }

    @Test
    fun accentSitsAboveTheLetter() {
        val plain = glyphRows('e')
        val accented = glyphRows('é')
        assertTrue(accented[0] != 0)
        assertContentEquals(plain.copyOfRange(2, 8), accented.copyOfRange(2, 8))
        assertEquals(0, glyphRows('É')[7])
    }

    @Test
    fun typographicVariantsUseTheirKeyboardGlyph() {
        assertContentEquals(glyphRows('\''), glyphRows('’'))
        assertContentEquals(glyphRows('"'), glyphRows('“'))
        assertContentEquals(glyphRows(' '), glyphRows('\u00A0'))
        assertContentEquals(glyphRows(' '), glyphRows('\u202F'))
    }

    @Test
    fun unknownCharacterStaysASolidBlock() {
        assertTrue(glyphRows('漢').all { it == 0xFF })
    }
}
