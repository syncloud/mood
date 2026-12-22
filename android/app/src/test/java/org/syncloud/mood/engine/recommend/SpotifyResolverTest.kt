package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.failure.Failures
import org.syncloud.mood.engine.log.RecordingLog
import org.syncloud.mood.engine.model.NotConnectedException
import org.syncloud.mood.engine.spotify.SpotifyApiException
import java.io.IOException

class SpotifyResolverTest {

    private val spotify = FakeSpotify()
    private val listenBrainz = FakeListenBrainz()
    private val resolver = SpotifyResolver(spotify, listenBrainz, RecordingLog())

    private fun candidate(): Candidate = Candidate(artist = "Pixies", title = "Where Is My Mind?", recordingMbid = "p1")

    @Test
    fun fatalErrorsAreLoginAndRateLimitFailures() {
        listOf(
            FatalCase("expired token", SpotifyApiException(401, "expired", "", "/tracks/x"), true),
            FatalCase("missing scope", SpotifyApiException(403, "forbidden", "", "/tracks/x"), true),
            FatalCase("rate limited", SpotifyApiException(429, "slow down", "", "/search"), true),
            FatalCase("logged out", NotConnectedException(), true),
            FatalCase("logged out underneath", Failures.wrap("read spotify library", NotConnectedException()), true),
            FatalCase("wrapped expiry", Failures.wrap("resolve", SpotifyApiException(401, "expired", "", "/search")), true),
            FatalCase("unknown track", SpotifyApiException(404, "not found", "", "/tracks/x"), false),
            FatalCase("server error", SpotifyApiException(502, "bad gateway", "", "/search"), false),
            FatalCase("network", IOException("reset"), false),
        ).forEach { case ->
            assertEquals(case.name, case.fatal, SpotifyFailure.fatal(case.error))
        }
    }

    @Test
    fun aFatalTrackLookupAbortsTheResolution() = runBlocking {
        listenBrainz.spotify["p1"] = listOf("mind")
        spotify.lookupFailure = SpotifyApiException(401, "expired", "", "/tracks/mind")

        val error = runCatching { resolver.resolve(candidate()) }.exceptionOrNull()

        assertTrue("$error", error != null && SpotifyApiException.isStatus(error, 401))
        assertEquals(listOf("mind"), spotify.lookups)
        assertTrue("searched after a fatal error: ${spotify.searches}", spotify.searches.isEmpty())
    }

    @Test
    fun aMissingMappedTrackFallsBackToSearch() = runBlocking {
        listenBrainz.spotify["p1"] = listOf("gone")
        spotify.addCatalog(World.spotifyTrack("mind", "Where Is My Mind?", "Pixies", "P1"))

        val track = resolver.resolve(candidate())

        assertEquals("spotify:track:mind", track?.uri)
        assertEquals(listOf("gone"), spotify.lookups)
        assertEquals(1, spotify.searches.size)
    }
}
