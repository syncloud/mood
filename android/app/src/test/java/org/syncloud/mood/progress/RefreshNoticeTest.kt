package org.syncloud.mood.progress

import org.junit.Assert.assertEquals
import org.junit.Test
import org.syncloud.mood.engine.recommend.Activity

class RefreshNoticeTest {

    @Test
    fun noticeShowsTheSameProgressAsTheBadge() {
        listOf(
            NoticeCase("before the first status", Activity(), RefreshNotice("Updating your music", 0, 0), indeterminate = true),
            NoticeCase("library sync", Activity("library"), RefreshNotice("Syncing your liked songs and playlists", 0, 0), indeterminate = true),
            NoticeCase("candidate search", Activity("candidates"), RefreshNotice("Searching for new songs", 0, 0), indeterminate = true),
            NoticeCase("liked songs", Activity("taste", 30, 120), RefreshNotice("Analysing your liked songs 30/120", 30, 120), indeterminate = false),
            NoticeCase("liked songs without a total", Activity("taste"), RefreshNotice("Analysing your liked songs", 0, 0), indeterminate = true),
            NoticeCase("analysis", Activity("analysis", 128, 450), RefreshNotice("Analysing new songs 128/450", 128, 450), indeterminate = false),
            NoticeCase("analysis overshoot", Activity("analysis", 460, 450), RefreshNotice("Analysing new songs 460/450", 450, 450), indeterminate = false),
            NoticeCase("analysis without a total", Activity("analysis"), RefreshNotice("Analysing new songs", 0, 0), indeterminate = true),
            NoticeCase("pool build", Activity("pool"), RefreshNotice("Building your recommendations", 0, 0), indeterminate = true),
        ).forEach { case ->
            val notice = RefreshNotice.of(case.activity)
            assertEquals(case.name, case.expected, notice)
            assertEquals(case.name, case.indeterminate, notice.indeterminate)
        }
    }
}
