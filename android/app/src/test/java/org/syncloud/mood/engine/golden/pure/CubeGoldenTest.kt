package org.syncloud.mood.engine.golden.pure

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.cube.AxesValidation
import org.syncloud.mood.engine.cube.Axis
import org.syncloud.mood.engine.cube.AxisKeys
import org.syncloud.mood.engine.cube.Derive
import org.syncloud.mood.engine.cube.DeviceChoice
import org.syncloud.mood.engine.cube.Enricher
import org.syncloud.mood.engine.cube.FakeDeezer
import org.syncloud.mood.engine.cube.FakeMusicBrainz
import org.syncloud.mood.engine.cube.Keys
import org.syncloud.mood.engine.cube.Normalization
import org.syncloud.mood.engine.cube.Novelty
import org.syncloud.mood.engine.cube.OriginalYear
import org.syncloud.mood.engine.cube.Percentiles
import org.syncloud.mood.engine.cube.Point
import org.syncloud.mood.engine.cube.Satisfy
import org.syncloud.mood.engine.cube.Selection
import org.syncloud.mood.engine.cube.SongRef
import org.syncloud.mood.engine.golden.world.WorldFiles
import org.syncloud.mood.engine.log.SilentLog
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.Features
import org.syncloud.mood.engine.model.InvalidRequestException
import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.model.SongMeta
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.time.Instants
import java.io.File

class CubeGoldenTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val fixture = GoldenFixtures.load("cube.json", CubeFixture.serializer())

    @Test
    fun percentilesGiveTheSameRanks() {
        assertEquals(13, fixture.percentiles.size)
        fixture.percentiles.forEachIndexed { i, case ->
            val ranks = Percentiles.of(case.values).toList()
            assertEquals("percentiles $i size", case.ranks.size, ranks.size)
            case.ranks.forEachIndexed { r, expected -> assertEquals("percentiles $i rank $r", expected, ranks[r], 0.0) }
        }
    }

    @Test
    fun normalizationGivesTheSameValuesAndEras() {
        assertEquals(7, fixture.normalize.size)
        assertEquals(36, fixture.era.size)
        fixture.normalize.forEachIndexed { i, case ->
            val out = Normalization.normalize(case.raw, case.currentYear)
            assertEquals("normalize $i size", case.out.size, out.size)
            case.out.forEachIndexed { p, expected -> GoldenAssert.values("normalize $i point $p", expected, out[p]) }
        }
        fixture.era.forEach { case ->
            assertEquals("era ${case.year} in ${case.currentYear}", case.value, Normalization.eraValue(case.year, case.currentYear), 0.0)
        }
    }

    @Test
    fun rawValuesDeriveTheSameAxesFromHeads() {
        assertEquals(12, fixture.raw.size)
        fixture.raw.forEachIndexed { i, case ->
            val f = case.features
            val features = Features(f.key, f.relaxed, f.aggressive, f.happy, f.sad, f.danceability, f.acoustic, f.electronic, f.instrumental)
            GoldenAssert.values("raw $i", case.values, Derive.rawValues(features))
        }
    }

    @Test
    fun noveltyGivesTheSameLevels() {
        val novelty = Novelty(fixture.novelty.library.map { library(it) }, fixture.novelty.events.map { event(it) })
        assertEquals(68, fixture.novelty.probes.size)
        fixture.novelty.probes.forEachIndexed { i, probe ->
            val value = novelty.of(probe.uri, probe.artist, probe.via)
            val label = "novelty $i ${probe.uri} by ${probe.artist} via '${probe.via}'"
            assertEquals("$label ok", probe.ok, value != null)
            if (value != null) assertEquals(label, probe.value, value, 0.0)
        }
    }

    @Test
    fun satisfiesCoordinateAndDistanceGiveTheSameResults() {
        assertEquals(200, fixture.satisfies.size)
        fixture.satisfies.forEachIndexed { i, case ->
            val p = point(case.point)
            val a = Axis(case.axis.key, case.axis.value)
            val label = "satisfies $i ${case.point.uri} ${a.key}=${a.value}"
            assertEquals("$label satisfies", case.satisfies, Satisfy.satisfies(p, a))
            val coordinate = Satisfy.coordinate(p, a)
            assertEquals("$label coordinateOk", case.coordinateOk, coordinate != null)
            if (coordinate != null) assertEquals("$label coordinate", case.coordinate, coordinate, GoldenAssert.TOLERANCE)
            val distance = Selection.distance(p, listOf(a))
            assertEquals("$label distanceOk", case.distanceOk, distance != null)
            if (distance != null) assertEquals("$label distance", case.distance, distance, GoldenAssert.TOLERANCE)
        }
    }

    @Test
    fun selectionPicksTheSameSongsInTheSameOrder() {
        assertEquals(1, fixture.select.size)
        val case = fixture.select[0]
        assertEquals(200, case.points.size)
        assertEquals(46, case.requests.size)
        val points = case.points.map { point(it) }
        case.requests.forEachIndexed { r, request ->
            val axes = request.axes.map { Axis(it.key, it.value) }
            val picks = Selection.select(points, axes, request.blocked.toSet(), request.limit, request.perArtist)
            val label = "select request $r ${axes.joinToString { "${it.key}=${it.value}" }}"
            assertEquals("$label uris", request.picks.map { it.uri }, picks.map { it.point.uri })
            request.picks.forEachIndexed { k, expected ->
                assertEquals("$label pick $k distance", expected.distance, picks[k].distance, GoldenAssert.TOLERANCE)
                assertEquals("$label pick $k score", expected.score, picks[k].score, GoldenAssert.TOLERANCE)
                assertEquals("$label pick $k failed", expected.failed, picks[k].failed)
            }
            val tally = Satisfy.tally(picks)
            assertEquals("$label exact", request.exact, tally.exact)
            assertEquals("$label relaxed", request.relaxed, tally.relaxed)
        }
    }

    @Test
    fun validationAcceptsTheSameAxes() {
        assertEquals(12, fixture.validate.size)
        fixture.validate.forEachIndexed { i, case ->
            val valid = try {
                AxesValidation.validate(case.axes.map { Axis(it.key, it.value) })
                true
            } catch (e: InvalidRequestException) {
                false
            }
            assertEquals("validate $i", case.valid, valid)
        }
    }

    @Test
    fun deviceChoicePicksTheSameDevice() {
        assertEquals(9, fixture.chooseDevice.size)
        fixture.chooseDevice.forEachIndexed { i, case ->
            val device = DeviceChoice.choose(case.devices)
            assertEquals("chooseDevice $i found", case.found, device != null)
            assertEquals("chooseDevice $i id", case.id, device?.id.orEmpty())
        }
    }

    @Test
    fun originalYearAndKeysGiveTheSameResults() {
        assertEquals(5, fixture.originalYear.size)
        assertEquals(24, fixture.keys.size)
        fixture.originalYear.forEachIndexed { i, case ->
            assertEquals("originalYear $i", case.year, OriginalYear.of(case.byIsrc, case.found, case.artist, case.title))
        }
        fixture.keys.forEachIndexed { i, case ->
            assertEquals("keys $i artist ${case.artist}", case.artistKey, Keys.artist(case.artist))
            assertEquals("keys $i track ${case.artist} / ${case.title}", case.trackKey, Keys.track(case.artist, case.title))
        }
    }

    @Test
    fun dueOrdersUncheckedThenMissingThenStaleSongs() = runBlocking {
        assertEquals(4, fixture.due.size)
        val db = open("due")
        try {
            fixture.due.forEachIndexed { i, case ->
                val now = Instants.parse(case.now)
                val enricher = Enricher(FakeDeezer(), FakeMusicBrainz(), db.songMeta, { now }, SilentLog)
                val known = case.known.associate { it.uri to meta(it) }
                val due = enricher.due(case.songs.map { song(it) }, known, case.limit).map { it.uri }
                assertEquals("due $i", case.uris, due)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun enrichStoresTheSameMetadata() = runBlocking {
        assertEquals(5, fixture.enrich.size)
        fixture.enrich.forEachIndexed { i, case ->
            val db = open("enrich$i")
            try {
                val now = Instants.parse(case.now)
                val musicBrainz = if (case.mbNil) FakeMusicBrainz() else FixtureMusicBrainz(case)
                val enricher = Enricher(FixtureDeezer(case), musicBrainz, db.songMeta, { now }, SilentLog)
                val known = LinkedHashMap<String, SongMeta>()
                for (row in case.known) known[row.uri] = meta(row)
                val outcome = enricher.enrich(case.songs.map { song(it) }, known, case.limit)
                assertEquals("enrich $i done", case.done, outcome.done)
                assertEquals("enrich $i failed", case.failed, outcome.error != null)
                val stored = db.songMeta.all().values.sortedBy { it.uri }
                assertEquals("enrich $i stored uris", case.stored.map { it.uri }, stored.map { it.uri })
                case.stored.forEachIndexed { s, expected ->
                    val actual = stored[s]
                    val label = "enrich $i stored ${expected.uri}"
                    assertEquals("$label deezerId", expected.deezerId, actual.deezerId)
                    assertEquals("$label rank", expected.rank, actual.rank)
                    assertEquals("$label year", expected.year, actual.year)
                    assertEquals("$label checkedAt", Instants.parse(expected.checkedAt), actual.checkedAt)
                }
            } finally {
                db.close()
            }
        }
    }

    private fun open(name: String): Database = Database.open(BundledSQLiteDriver(), File(folder.newFolder(name), "mood.db").path, Dispatchers.IO, WorldFiles.DIMENSION)

    private fun point(row: PointRow): Point = Point(
        uri = row.uri,
        name = row.name,
        artist = row.artist,
        album = row.album,
        imageUrl = row.imageUrl,
        isrc = row.isrc,
        vectorKey = row.vectorKey,
        artistKey = row.artistKey,
        trackKey = row.trackKey,
        library = row.library,
        values = row.values,
        year = row.year,
        modern = (row.values[AxisKeys.ERA] ?: 0.0) >= GO_MODERN_FLOOR,
        heads = row.heads,
        acoustic = row.acoustic,
        electronic = row.electronic,
        audio = row.audio,
    )

    private fun library(row: LibraryRow): LibraryTrack =
        LibraryTrack(row.uri, row.name, row.artist, row.isrc, row.durationMs, Instants.parse(row.addedAt), row.weight, row.releaseYear)

    private fun event(row: EventRow): Event =
        Event(row.uri, row.name, row.artist, row.kind, row.positionMs, row.durationMs, Instants.parse(row.at))

    private fun song(row: SongRefRow): SongRef = SongRef(row.uri, row.name, row.artist, row.isrc)

    private fun meta(row: SongMetaRow): SongMeta = SongMeta(row.uri, row.deezerId, row.rank, row.year, Instants.parse(row.checkedAt))

    private companion object {
        const val GO_MODERN_FLOOR = 0.6
    }
}
