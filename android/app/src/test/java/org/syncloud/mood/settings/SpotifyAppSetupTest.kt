package org.syncloud.mood.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SpotifyAppSetupTest {

    @Test
    fun listsEverythingTheSpotifyDashboardNeeds() {
        assertEquals(
            listOf(
                SetupEntry("Redirect URI", "syncloud-mood://login"),
                SetupEntry("Redirect URI", "syncloud-mood://remote"),
                SetupEntry("Android package", "org.syncloud.mood"),
                SetupEntry("SHA1 fingerprint", "96:C2"),
            ),
            SpotifyAppSetup.entries("org.syncloud.mood", "96:C2"),
        )
    }
}
