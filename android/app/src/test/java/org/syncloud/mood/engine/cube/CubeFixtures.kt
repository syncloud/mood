package org.syncloud.mood.engine.cube

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.log.SilentLog
import org.syncloud.mood.engine.musicbrainz.Artist
import org.syncloud.mood.engine.musicbrainz.ArtistCredit
import org.syncloud.mood.engine.musicbrainz.Recording
import org.syncloud.mood.engine.store.Database
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.abs

object CubeFixtures {

    val NOW: Instant = Instant.parse("2026-12-19T12:00:00Z")
    const val DIMENSION = 3

    fun open(folder: TemporaryFolder): Database = Database.open(BundledSQLiteDriver(), File(folder.newFolder(), "mood.db").path, Dispatchers.IO, DIMENSION)

    fun service(
        db: Database,
        heads: HeadsApi = FakeHeads(),
        deezer: DeezerApi = FakeDeezer(),
        musicBrainz: MusicBrainzApi = FakeMusicBrainz(),
        spotify: SpotifyApi = FakeSpotify(),
        playlist: PlaylistApi = FakePlaylist(),
    ): CubeService = CubeService(
        db = db,
        indexer = Indexer(db.vectors, db.features, heads) { NOW },
        enricher = Enricher(deezer, musicBrainz, db.songMeta, { NOW }, SilentLog),
        spotify = spotify,
        playlist = playlist,
        now = { NOW },
        log = SilentLog,
        zone = ZoneOffset.UTC,
    )

    suspend fun putVector(db: Database, key: String, energy: Float, mood: Float) {
        db.vectors.put(key, "test", floatArrayOf(energy, mood, 0.1f), NOW)
    }

    suspend fun putSound(db: Database, key: String, energy: Float, mood: Float, sound: Float) {
        db.vectors.put(key, "test", floatArrayOf(energy, mood, sound), NOW)
    }

    fun energyMoodNovelty(energy: Double, mood: Double, novelty: Double): List<Axis> =
        listOf(Axis(AxisKeys.ENERGY, energy), Axis(AxisKeys.MOOD, mood), Axis(AxisKeys.NOVELTY, novelty))

    fun find(points: List<Point>, uri: String): Point? = points.firstOrNull { it.uri == uri }

    fun near(a: Double, b: Double): Boolean = abs(a - b) < 1e-9

    fun values(values: Map<String, Double>): Point = Point(values = values)

    fun heads(mixed: Double, acoustic: Double, electronic: Double): Point =
        Point(values = mapOf(AxisKeys.ELECTRONIC to mixed), heads = true, acoustic = acoustic, electronic = electronic)

    fun recording(title: String, artist: String, date: String): Recording =
        Recording(title = title, firstReleaseDate = date, artistCredit = listOf(ArtistCredit(name = artist, artist = Artist(name = artist))))
}
