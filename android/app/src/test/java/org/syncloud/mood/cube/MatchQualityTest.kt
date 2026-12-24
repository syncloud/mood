package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchQualityTest {

    @Test
    fun everyPickMatches() {
        assertEquals("30 exact", MatchQuality.text(exact = 30, relaxed = 0, count = 30, continuous = false))
    }

    @Test
    fun someExactThenTheClosest() {
        assertEquals("4 exact + closest", MatchQuality.text(exact = 4, relaxed = 2, count = 30, continuous = false))
    }

    @Test
    fun noExactMatch() {
        assertEquals("no exact match, closest", MatchQuality.text(exact = 0, relaxed = 1, count = 30, continuous = false))
    }

    @Test
    fun cubeTapsWithoutQualityShowNothing() {
        assertEquals("", MatchQuality.text(exact = 0, relaxed = 0, count = 30, continuous = true))
        assertEquals("12 exact + closest", MatchQuality.text(exact = 12, relaxed = 1, count = 30, continuous = true))
    }

    @Test
    fun nothingToReportWithoutSongs() {
        assertEquals("", MatchQuality.text(exact = 0, relaxed = 0, count = 0, continuous = false))
    }
}
