package org.syncloud.mood.engine.recommend

import org.junit.Assert.assertEquals
import org.junit.Test

class DiversityTest {

    @Test
    fun limitPerArtist() {
        val input = listOf(Candidate("A", "1"), Candidate("a", "2"), Candidate("A feat. B", "3"), Candidate("B", "4"))

        val out = Diversity.limitPerArtist(input, 2)

        assertEquals(3, out.size)
        assertEquals("4", out[2].title)
    }
}
