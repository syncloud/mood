package org.syncloud.mood.progress

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.recommend.Activity

class ProgressStageTest {

    @Test
    fun everyPhaseIsNamedInPlainWords() {
        listOf(
            StageCase("idle has no stage", Activity(), null, "", null),
            StageCase("library sync", Activity("library"), "Reading your liked songs", "", null),
            StageCase("liked songs", Activity("taste", 120, 300), "Listening to your liked songs", "120 of 300 analysed", 0.4f),
            StageCase("candidate search", Activity("candidates"), "Finding new songs like them", "", null),
            StageCase("new songs", Activity("analysis", 0, 500), "Listening to new songs", "0 of 500 analysed", 0f),
            StageCase("new songs overshoot stays full", Activity("analysis", 510, 500), "Listening to new songs", "500 of 500 analysed", 1f),
            StageCase("new songs without a total", Activity("analysis"), "Listening to new songs", "", null),
            StageCase("pool build", Activity("pool"), "Finishing up", "", null),
            StageCase("unknown phase", Activity("export"), "Working", "", null),
        ).forEach { case ->
            val stage = ProgressStage.of(case.activity)
            assertEquals(case.name, case.title, stage?.title)
            assertEquals(case.name, case.count, stage?.count.orEmpty())
            assertEquals(case.name, case.fraction, stage?.fraction)
        }
    }

    @Test
    fun analysisStagesSayWhereTheWorkHappens() {
        listOf(Activity("taste", 1, 2), Activity("analysis", 1, 2)).forEach { activity ->
            val detail = ProgressStage.of(activity)!!.detail
            assertTrue(detail, detail.contains("30-second preview") && detail.contains("on this phone"))
        }
    }

    @Test
    fun idleIsNotAStage() {
        assertNull(ProgressStage.of(Activity()))
    }
}
