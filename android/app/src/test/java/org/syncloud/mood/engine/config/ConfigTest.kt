package org.syncloud.mood.engine.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ConfigTest {

    @Test
    fun defaults() {
        val config = Config()

        assertEquals("syncloud-mood://login", config.spotifyRedirectUri)
        assertEquals(50, config.playlistSize)
        assertEquals("Syncloud Mood", config.playlistName)
        assertEquals("Syncloud Mood Now", config.nowPlaylistName)
        assertEquals(4, config.analysisWorkers)
    }

    @Test
    fun userAgentNamesTheProjectWithoutAnEmail() {
        val config = Config()

        assertEquals("SyncloudMood/" + Config.VERSION + " ( https://syncloud.org )", config.userAgent)
        assertFalse(config.userAgent.contains("@"))
    }
}
