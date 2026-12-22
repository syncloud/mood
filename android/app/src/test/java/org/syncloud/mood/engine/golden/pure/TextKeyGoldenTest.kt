package org.syncloud.mood.engine.golden.pure

import org.junit.Assert.assertEquals
import org.junit.Test
import org.syncloud.mood.engine.textkey.SimpleCase
import org.syncloud.mood.engine.textkey.TextKey
import org.syncloud.mood.engine.textkey.Whitespace

class TextKeyGoldenTest {

    private val fixture = GoldenFixtures.load("textkey.json", TextKeyFixture.serializer())

    @Test
    fun titlesAndArtistsGiveTheSameKeys() {
        assertEquals(348, fixture.cases.size)
        fixture.cases.forEachIndexed { i, case ->
            assertEquals("case $i title of ${case.input}", case.title, TextKey.title(case.input))
            assertEquals("case $i artist of ${case.input}", case.artist, TextKey.artist(case.input))
        }
    }

    @Test
    fun trackKeysAreTheSame() {
        assertEquals(50, fixture.tracks.size)
        fixture.tracks.forEachIndexed { i, case ->
            assertEquals("track $i ${case.artist} / ${case.title}", case.key, TextKey.track(case.artist, case.title))
        }
    }

    @Test
    fun trimStripsUnicodeWhitespace() {
        assertEquals(10, fixture.trim.size)
        fixture.trim.forEachIndexed { i, case -> assertEquals("trim $i", case.output, Whitespace.trim(case.input)) }
    }

    @Test
    fun caseMappingGivesTheSameText() {
        assertEquals(6, fixture.lower.size)
        assertEquals(7, fixture.upper.size)
        fixture.lower.forEachIndexed { i, case -> assertEquals("lower $i ${case.input}", case.output, SimpleCase.lower(case.input)) }
        fixture.upper.forEachIndexed { i, case -> assertEquals("upper $i ${case.input}", case.output, SimpleCase.upper(case.input)) }
    }
}
