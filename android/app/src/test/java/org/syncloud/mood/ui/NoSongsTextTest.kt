package org.syncloud.mood.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.syncloud.mood.engine.recommend.Activity

class NoSongsTextTest {

    @Test
    fun anEmptyPickSaysWhyInPlace() {
        listOf(
            NoSongsCase("analysing new songs", Activity("analysis", 120, 450), false, true, "No songs here yet, still analysing new songs (120 of 450)"),
            NoSongsCase("analysing liked songs", Activity("taste", 30, 300), false, false, "No songs here yet, still analysing your liked songs (30 of 300)"),
            NoSongsCase("an overshoot is capped", Activity("analysis", 460, 450), false, true, "No songs here yet, still analysing new songs (450 of 450)"),
            NoSongsCase("reading the library", Activity("library"), false, true, "No songs here yet, still reading your liked songs"),
            NoSongsCase("finding new songs", Activity("candidates"), false, true, "No songs here yet, still finding new songs"),
            NoSongsCase("finishing up", Activity("pool"), false, true, "No songs here yet, still finishing up"),
            NoSongsCase("a daily refresh analysing", Activity("analysis", 5, 50), true, true, "No songs here yet, still analysing new songs (5 of 50)"),
            NoSongsCase("first run stopped", Activity(), false, true, "No songs here yet, the first run hasn't finished"),
            NoSongsCase("cube after the first run", Activity(), true, true, "No songs near this spot, try another or turn the cube"),
            NoSongsCase("circle after the first run", Activity(), true, false, "No songs for these words, try fewer words"),
        ).forEach { case ->
            assertEquals(case.name, case.expected, NoSongsText.of(case.activity, case.firstRunDone, case.cube))
        }
    }

    @Test
    fun neverShowsTheEngineText() {
        listOf(Activity(), Activity("analysis", 1, 2), Activity("library")).forEach { activity ->
            listOf(true, false).forEach { done ->
                val text = NoSongsText.of(activity, done, true)
                assertFalse(text, text.contains("not found"))
            }
        }
    }
}
