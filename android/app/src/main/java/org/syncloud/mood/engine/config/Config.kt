package org.syncloud.mood.engine.config

import org.syncloud.mood.engine.deezer.DeezerClient
import org.syncloud.mood.engine.listenbrainz.ListenBrainzClient
import org.syncloud.mood.engine.musicbrainz.MusicBrainzClient
import org.syncloud.mood.engine.spotify.SpotifyClient
import org.syncloud.mood.engine.spotify.SpotifyOAuth
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

data class Config(
    val spotifyRedirectUri: String = "syncloud-mood://login",
    val userAgent: String = USER_AGENT,
    val playlistName: String = "Syncloud Mood",
    val nowPlaylistName: String = "Syncloud Mood Now",
    val playlistSize: Int = 50,
    val poolSize: Int = 450,
    val libraryLimit: Int = 5000,
    val seedEmbedLimit: Int = 300,
    val candidateEmbedLimit: Int = 500,
    val analysisWorkers: Int = 4,
    val spotifyApiUrl: String = SpotifyClient.DEFAULT_BASE_URL,
    val spotifyAuthorizeUrl: String = SpotifyOAuth.DEFAULT_AUTHORIZE_URL,
    val spotifyTokenUrl: String = SpotifyOAuth.DEFAULT_TOKEN_URL,
    val deezerUrl: String = DeezerClient.DEFAULT_BASE_URL,
    val musicBrainzUrl: String = MusicBrainzClient.DEFAULT_BASE_URL,
    val listenBrainzUrl: String = ListenBrainzClient.DEFAULT_LABS_URL,
    val deezerInterval: Duration = 120.milliseconds,
    val musicBrainzInterval: Duration = 1100.milliseconds,
    val listenBrainzInterval: Duration = 250.milliseconds,
    val httpTimeout: Duration = 30.seconds,
    val requestTimeout: Duration = 150.seconds,
) {
    companion object {
        const val VERSION = "0.1"
        const val USER_AGENT = "SyncloudMood/$VERSION ( https://syncloud.org )"
    }
}
