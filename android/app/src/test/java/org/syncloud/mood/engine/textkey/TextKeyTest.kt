package org.syncloud.mood.engine.textkey

import org.junit.Assert.assertEquals
import org.junit.Test

class TextKeyTest {

    @Test
    fun titleStripsDecorations() {
        listOf("Karma Police", "Karma Police - Remastered 2017", "Karma Police (feat. Someone)", "KARMA POLICE!", "Karma Police [Live]").forEach {
            assertEquals(it, "karmapolice", TextKey.title(it))
        }
    }

    @Test
    fun titleFallsBackWhenEverythingIsStripped() {
        assertEquals("intro", TextKey.title("(Intro)"))
    }

    @Test
    fun artistStripsFeaturing() {
        assertEquals("milesdavis", TextKey.artist("Miles Davis feat. John Coltrane"))
    }

    @Test
    fun trackKeepsNonLatin() {
        assertEquals("кино|группакрови", TextKey.track("Кино", "Группа крови"))
    }

    @Test
    fun titleKeepsWithInName() {
        assertEquals("staywithme", TextKey.title("Stay With Me"))
    }

    @Test
    fun lowercasesEachCodePointWithoutContext() {
        assertEquals("οδυσσεασ", TextKey.title("ΟΔΥΣΣΕΑΣ"))
    }

    @Test
    fun trimsWhitespaceButNotControlOrZeroWidthCharacters() {
        assertEquals("x", Whitespace.trim("\u0085x\u00a0"))
        assertEquals("\u001cx", Whitespace.trim("\u001cx"))
        assertEquals("\u200bx", Whitespace.trim("\u200bx"))
    }
}
