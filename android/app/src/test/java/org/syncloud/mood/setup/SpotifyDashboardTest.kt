package org.syncloud.mood.setup

import org.junit.Assert.assertEquals
import org.junit.Test

class SpotifyDashboardTest {

    @Test
    fun linksToTheAppSettings() {
        assertEquals(
            "https://developer.spotify.com/dashboard/0123456789abcdef0123456789abcdef/settings",
            SpotifyDashboard.appSettings(" 0123456789abcdef0123456789abcdef "),
        )
    }
}
