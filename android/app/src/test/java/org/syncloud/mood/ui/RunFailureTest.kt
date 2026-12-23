package org.syncloud.mood.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class RunFailureTest {

    @Test
    fun engineErrorsBecomePlainWords() {
        listOf(
            FailureCase(
                "no internet while reading the library",
                "read spotify library: Unable to resolve host \"api.spotify.com\": No address associated with hostname",
                "The phone couldn't reach the internet.",
            ),
            FailureCase("a timeout", "timeout", "The phone couldn't reach the internet."),
            FailureCase("a refused connection", "Failed to connect to api.deezer.com/1.2.3.4:443", "The phone couldn't reach the internet."),
            FailureCase(
                "rate limited",
                "read spotify library: spotify /me/tracks: HTTP 429 API rate limit exceeded",
                "Spotify asked for a pause after too many requests.",
            ),
            FailureCase(
                "not the app's owner",
                "read spotify library: spotify /me/tracks: HTTP 403 Check settings on developer.spotify.com/dashboard, the user may not be registered.",
                "Spotify refused this account. Log in as the owner of your Spotify app, or add this account under User Management.",
            ),
            FailureCase("no premium", "write playlist: spotify /me/playlists: HTTP 403 Premium required", "Spotify needs a Premium account for this."),
            FailureCase("login refused", "read spotify library: Spotify no longer accepts this login, log in again", "Spotify didn't accept the login."),
            FailureCase(
                "nothing found",
                "no recommendations found",
                "No new songs turned up. They are found through your liked songs, so like a few more on Spotify.",
            ),
            FailureCase("library other", "read spotify library: unexpected end of stream", "Your liked songs couldn't be read from Spotify."),
            FailureCase("playlist other", "write playlist: spotify /playlists/x/tracks: HTTP 400 bad", "The Syncloud Mood playlist couldn't be saved on Spotify."),
            FailureCase("storage", "clean up storage: disk I/O error", "Storage on this phone couldn't be tidied up."),
            FailureCase("deezer", "deezer: DataException no data (code 800)", "Deezer, where the previews come from, didn't answer."),
            FailureCase("listenbrainz", "listenbrainz similar recordings: HTTP 502", "ListenBrainz or MusicBrainz, where similar songs come from, didn't answer."),
            FailureCase("anything else", "boom", "Something went wrong."),
        ).forEach { case ->
            assertEquals(case.name, case.expected, RunFailure.text(case.error))
        }
    }
}
