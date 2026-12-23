package org.syncloud.mood.engine.recommend

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.deezer.Track as DeezerTrack

class ScoreTest {

    @Test
    fun prefersSoundThenVotesAndPenalisesPopularity() {
        assertTrue("audio should dominate", Score.of(0.8, 1.0, 0.0) > Score.of(0.7, 1.0, 0.0))
        assertTrue("more votes should score higher", Score.of(0.5, 5.0, 0.0) > Score.of(0.5, 1.0, 0.0))
        assertTrue("popular tracks should be penalised", Score.of(0.5, 1.0, 1.0) < Score.of(0.5, 1.0, 0.0))
        assertEquals("negative votes must not produce NaN", Score.of(0.5, 0.0, 0.0), Score.of(0.5, -3.0, 0.0), 0.0)
    }

    @Test
    fun popularityUsesTheDeezerRank() {
        assertEquals(0.5, Popularity.of(Candidate("A", "B")), 0.0)
        assertEquals(0.3, Popularity.of(Candidate("A", "B", hasDeezer = true, deezer = DeezerTrack(rank = 300000))), 1e-12)
        assertEquals(1.0, Popularity.of(Candidate("A", "B", hasDeezer = true, deezer = DeezerTrack(rank = 3000000))), 0.0)
    }
}
