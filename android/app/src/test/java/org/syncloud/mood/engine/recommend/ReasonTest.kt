package org.syncloud.mood.engine.recommend

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ReasonTest {

    @Test
    fun namesTheSeedsAndTheSound() {
        val c = Candidate(
            artist = "",
            title = "",
            via = Via.LISTENBRAINZ,
            seeds = mutableListOf("'Karma Police' by Radiohead", "Radiohead"),
            vector = floatArrayOf(1f),
            audio = 0.8234,
            audioLabel = "your taste",
        )
        assertEquals("Similar to 'Karma Police' by Radiohead (ListenBrainz) and 1 more · sounds 0.82 like your taste", Reason.of(c))
        assertFalse(
            "no audio part without a vector",
            Reason.of(Candidate(artist = "", title = "", via = Via.DEEZER_ARTIST, seeds = mutableListOf("x"))).contains("sounds"),
        )
    }
}
