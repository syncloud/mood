package org.syncloud.mood.engine.recommend

import kotlinx.coroutines.CoroutineScope
import org.syncloud.mood.engine.deezer.Artist as DeezerArtist
import org.syncloud.mood.engine.deezer.Track as DeezerTrack
import org.syncloud.mood.engine.listenbrainz.SimilarArtist
import org.syncloud.mood.engine.listenbrainz.SimilarRecording
import org.syncloud.mood.engine.log.RecordingLog
import org.syncloud.mood.engine.musicbrainz.Artist as MbArtist
import org.syncloud.mood.engine.musicbrainz.ArtistCredit
import org.syncloud.mood.engine.musicbrainz.Recording
import org.syncloud.mood.engine.spotify.Artist
import org.syncloud.mood.engine.spotify.ExternalIds
import org.syncloud.mood.engine.spotify.PlayHistory
import org.syncloud.mood.engine.spotify.SavedTrack
import org.syncloud.mood.engine.spotify.Track
import org.syncloud.mood.engine.storage.Housekeeping
import org.syncloud.mood.engine.storage.StorageMeter
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.SettingKeys
import java.time.Duration
import java.time.Instant

class World(val db: Database, scope: CoroutineScope, options: Options = Options(playlistSize = 10), afterRun: () -> Unit = {}) {

    val spotify = FakeSpotify()
    val deezer = FakeDeezer()
    val musicBrainz = FakeMusicBrainz()
    val listenBrainz = FakeListenBrainz()
    val embedder = FakeEmbedder()
    val log = RecordingLog()
    val meter = StorageMeter(db)

    @Volatile
    var now: Instant = Instant.parse("2026-12-17T12:00:00Z")

    private val clock = { now }

    val engine = Recommender(
        db = db,
        sync = LibrarySync(spotify, db.library, options.libraryLimit, clock, log),
        vectors = VectorCache(db.vectors, deezer, embedder, clock, log),
        source = CandidateSource(listenBrainz, deezer, MbidResolver(musicBrainz, db.mbids, clock, log), log),
        deezerResolver = DeezerResolver(deezer),
        spotifyResolver = SpotifyResolver(spotify, listenBrainz, log),
        playlist = PlaylistWriter(
            spotify,
            db.settings,
            PlaylistTarget(options.playlistName, PlaylistWriter.DISCOVER_DESCRIPTION, SettingKeys.PLAYLIST_ID, SettingKeys.PLAYLIST_URI),
            log,
        ),
        housekeeping = Housekeeping(db, options, meter, { Long.MAX_VALUE }, log),
        progress = Progress(),
        options = options,
        scope = scope,
        now = clock,
        log = log,
        afterRun = afterRun,
    )

    fun seedRadioheadScenario() {
        val karma = spotifyTrack("karma", "Karma Police", "Radiohead", "K1")
        val surprises = spotifyTrack("surprises", "No Surprises", "Radiohead", "N1")
        val creep = spotifyTrack("creep", "Creep", "Radiohead", "C1")
        spotify.saved += SavedTrack(addedAt = now.minus(Duration.ofHours(24)), track = karma)
        spotify.saved += SavedTrack(addedAt = now.minus(Duration.ofDays(400)), track = surprises)
        spotify.recent = listOf(PlayHistory(track = creep, playedAt = now))
        spotify.artists = listOf(Artist(name = "Radiohead"))

        deezer.tracks = listOf(
            deezerTrack(1, "Karma Police", "Radiohead", "K1", 900000),
            deezerTrack(2, "No Surprises", "Radiohead", "N1", 800000),
            deezerTrack(3, "Where Is My Mind?", "Pixies", "P1", 300000),
            deezerTrack(4, "Song 2", "Blur", "B1", 950000),
            deezerTrack(5, "Here Comes Your Man", "Pixies", "P2", 200000),
            deezerTrack(6, "Hysteria", "Muse", "M1", 500000),
            deezerTrack(7, "Creep", "Radiohead", "C1", 990000),
        )
        deezer.artists = listOf(DeezerArtist(id = 10, name = "Radiohead"), DeezerArtist(id = 11, name = "Pixies"), DeezerArtist(id = 12, name = "Muse"))
        deezer.related[10] = listOf(DeezerArtist(id = 12, name = "Muse"))
        deezer.top[11] = listOf(deezerTrack(5, "Here Comes Your Man", "Pixies", "P2", 200000))
        deezer.top[12] = listOf(deezerTrack(6, "Hysteria", "Muse", "M1", 500000))

        val radiohead = listOf(ArtistCredit(name = "Radiohead", artist = MbArtist(id = "ra", name = "Radiohead")))
        musicBrainz.byIsrc["K1"] = Recording(id = "rk", title = "Karma Police", artistCredit = radiohead)
        musicBrainz.byIsrc["N1"] = Recording(id = "rn", title = "No Surprises", artistCredit = radiohead)
        val similar = listOf(
            SimilarRecording(recordingMbid = "p1", recordingName = "Where Is My Mind?", artistCreditName = "Pixies", score = 100.0),
            SimilarRecording(recordingMbid = "b1", recordingName = "Song 2", artistCreditName = "Blur", score = 80.0),
            SimilarRecording(recordingMbid = "c1", recordingName = "Creep", artistCreditName = "Radiohead", score = 60.0),
            SimilarRecording(recordingMbid = "rn", recordingName = "No Surprises", artistCreditName = "Radiohead", score = 50.0),
        )
        listenBrainz.recordings["rk"] = similar
        listenBrainz.recordings["rn"] = similar
        listenBrainz.artists["ra"] = listOf(SimilarArtist(name = "Pixies", score = 10.0))
        listenBrainz.spotify["p1"] = listOf("mind")
        listenBrainz.spotify["b1"] = listOf("song2")

        spotify.addCatalog(karma)
        spotify.addCatalog(surprises)
        spotify.addCatalog(creep)
        spotify.addCatalog(spotifyTrack("mind", "Where Is My Mind?", "Pixies", "P1"))
        spotify.addCatalog(spotifyTrack("song2", "Song 2", "Blur", "B1"))
        spotify.addCatalog(spotifyTrack("man", "Here Comes Your Man", "Pixies", "P2"))
        spotify.addCatalog(spotifyTrack("hysteria", "Hysteria", "Muse", "M1"))

        embedder.vectors["preview:Karma Police"] = floatArrayOf(1f, 0f, 0f)
        embedder.vectors["preview:No Surprises"] = floatArrayOf(0.95f, 0.05f, 0f)
        embedder.vectors["preview:Where Is My Mind?"] = floatArrayOf(0.9f, 0.1f, 0f)
        embedder.vectors["preview:Song 2"] = floatArrayOf(0f, 1f, 0f)
        embedder.vectors["preview:Here Comes Your Man"] = floatArrayOf(0.8f, 0.2f, 0f)
        embedder.vectors["preview:Hysteria"] = floatArrayOf(0.85f, 0f, 0.15f)
        embedder.vectors["preview:Creep"] = floatArrayOf(0.97f, 0f, 0f)
    }

    companion object {

        const val DIMENSION = 3

        fun spotifyTrack(id: String, name: String, artist: String, isrc: String): Track = Track(
            id = id,
            uri = "spotify:track:$id",
            name = name,
            type = "track",
            durationMs = 200000,
            artists = listOf(Artist(name = artist)),
            externalIds = ExternalIds(isrc = isrc),
        )

        fun deezerTrack(id: Long, title: String, artist: String, isrc: String, rank: Int): DeezerTrack = DeezerTrack(
            id = id,
            title = title,
            isrc = isrc,
            duration = 200,
            rank = rank,
            preview = "preview:$title",
            artist = DeezerArtist(name = artist),
        )
    }
}
