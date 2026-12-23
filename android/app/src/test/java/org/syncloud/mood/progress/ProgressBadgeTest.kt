package org.syncloud.mood.progress

import org.junit.Assert.assertEquals
import org.junit.Test
import org.syncloud.mood.engine.recommend.Activity

class ProgressBadgeTest {

    @Test
    fun badgeFollowsThePhase() {
        listOf(
            BadgeCase("idle hides the badge", Activity(), null),
            BadgeCase("analysis counts previews", Activity("analysis", 128, 450), ProgressBadge("128/450", 128f / 450f)),
            BadgeCase("analysis starts empty", Activity("analysis", 0, 450), ProgressBadge("0/450", 0f)),
            BadgeCase("analysis finished", Activity("analysis", 450, 450), ProgressBadge("450/450", 1f)),
            BadgeCase("analysis overshoot keeps the ring full", Activity("analysis", 451, 450), ProgressBadge("451/450", 1f)),
            BadgeCase("analysis without a total", Activity("analysis", 0, 0), ProgressBadge("Analysing", null)),
            BadgeCase("liked songs count the same way", Activity("taste", 30, 120), ProgressBadge("30/120", 30f / 120f)),
            BadgeCase("liked songs without a total", Activity("taste", 0, 0), ProgressBadge("Analysing", null)),
            BadgeCase("library sync", Activity("library"), ProgressBadge("Syncing", null)),
            BadgeCase("candidate search", Activity("candidates"), ProgressBadge("Searching", null)),
            BadgeCase("pool build", Activity("pool"), ProgressBadge("Building", null)),
            BadgeCase("unknown phase still shows work", Activity("export"), ProgressBadge("Working", null)),
        ).forEach { case ->
            assertEquals(case.name, case.expected, ProgressBadge.of(case.activity))
        }
    }
}
