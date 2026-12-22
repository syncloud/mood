package org.syncloud.mood.engine.golden.world

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.cube.Axis
import org.syncloud.mood.engine.cube.CubeService
import org.syncloud.mood.engine.cube.Enricher
import org.syncloud.mood.engine.cube.FakeDeezer
import org.syncloud.mood.engine.cube.FakeMusicBrainz
import org.syncloud.mood.engine.cube.FakeSpotify
import org.syncloud.mood.engine.cube.Indexer
import org.syncloud.mood.engine.cube.PlayResult
import org.syncloud.mood.engine.failure.Failures
import org.syncloud.mood.engine.log.SilentLog
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.time.Instants
import java.io.File
import java.time.ZoneOffset

class CubeServiceGoldenTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun snapshotAndPlaysPickTheSameSongs() = runBlocking {
        val fixture = WorldFiles.load("cube_service.json", CubeServiceFixture.serializer())
        val now = Instants.parse(fixture.now)
        assertTrue(fixture.points.isNotEmpty() && fixture.plays.isNotEmpty() && fixture.plays.all { it.picks.isNotEmpty() })
        val path = File(folder.root, "mood.db")
        WorldFiles.copyDatabase(path)
        val db = Database.open(BundledSQLiteDriver(), path.path, Dispatchers.IO, WorldFiles.DIMENSION)
        try {
            val service = CubeService(
                db = db,
                indexer = Indexer(db.vectors, db.features, WorldHeads()) { now },
                enricher = Enricher(FakeDeezer(), FakeMusicBrainz(), db.songMeta, { now }, SilentLog),
                spotify = FakeSpotify(),
                playlist = WorldPlaylist(),
                now = { now },
                log = SilentLog,
                zone = ZoneOffset.UTC,
            )
            val points = service.snapshot().points
            assertEquals("point uris", fixture.points.map { it.uri }, points.map { it.uri })
            for ((i, expected) in fixture.points.withIndex()) WorldAssert.point("point $i ${expected.uri}", expected, points[i])
            assertEquals("feature count", fixture.featureCount, Rows.count(db, "SELECT COUNT(*) FROM features"))
            for ((i, expected) in fixture.plays.withIndex()) {
                val label = "play $i ${expected.axes}"
                val axes = expected.axes.map { Axis(it.key, it.value) }
                var result: PlayResult? = null
                val error = try {
                    result = service.play(axes)
                    ""
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Failures.message(e)
                }
                assertEquals("$label error", expected.error, error)
                val played = result ?: continue
                assertEquals("$label playlist", expected.playlistUri, played.playlistUri)
                assertEquals("$label started", expected.started, played.started)
                assertEquals("$label exact", expected.exact, played.exact)
                assertEquals("$label relaxed", expected.relaxed, played.relaxed)
                WorldAssert.picks(label, expected.picks, played.picks)
            }
        } finally {
            db.close()
        }
    }
}
