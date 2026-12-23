package org.syncloud.mood.engine.golden.world

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.syncloud.mood.engine.cube.Pick
import org.syncloud.mood.engine.cube.Point
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.Features
import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.model.MbidEntry
import org.syncloud.mood.engine.model.PoolTrack
import org.syncloud.mood.engine.model.Recommendation
import org.syncloud.mood.engine.model.SongMeta
import org.syncloud.mood.engine.time.Instants
import org.syncloud.mood.engine.vector.Float16

object WorldAssert {

    const val TOLERANCE = 1e-6

    fun recommendations(label: String, expected: List<RecommendationRow>, actual: List<Recommendation>, scoreTolerance: (RecommendationRow) -> Double = { TOLERANCE }) {
        assertEquals("$label recommendation uris", expected.map { it.uri }, actual.map { it.uri })
        for ((i, e) in expected.withIndex()) {
            val a = actual[i]
            val at = "$label recommendation $i ${e.uri}"
            assertEquals("$at name", e.name, a.name)
            assertEquals("$at artist", e.artist, a.artist)
            assertEquals("$at album", e.album, a.album)
            assertEquals("$at image", e.imageUrl, a.imageUrl)
            assertEquals("$at isrc", e.isrc, a.isrc)
            assertEquals("$at score", e.score, a.score, scoreTolerance(e))
            assertEquals("$at reason", e.reason, a.reason)
            assertEquals("$at run", e.runId, a.runId)
            assertEquals("$at position", e.position, a.position)
            assertEquals("$at created", Instants.parse(e.createdAt), a.createdAt)
        }
    }

    fun pool(label: String, expected: List<PoolRow>, actual: List<PoolTrack>) {
        assertEquals("$label pool uris", expected.map { it.uri }, actual.map { it.uri })
        for ((i, e) in expected.withIndex()) {
            val a = actual[i]
            val at = "$label pool $i ${e.uri}"
            assertEquals("$at name", e.name, a.name)
            assertEquals("$at artist", e.artist, a.artist)
            assertEquals("$at album", e.album, a.album)
            assertEquals("$at image", e.imageUrl, a.imageUrl)
            assertEquals("$at isrc", e.isrc, a.isrc)
            assertEquals("$at vector key", e.vectorKey, a.vectorKey)
            assertEquals("$at via", e.via, a.via)
            assertEquals("$at year", e.releaseYear, a.releaseYear)
            assertEquals("$at updated", Instants.parse(e.updatedAt), a.updatedAt)
        }
    }

    fun library(label: String, expected: List<LibraryRow>, actual: List<LibraryTrack>) {
        assertEquals("$label library uris", expected.map { it.uri }, actual.map { it.uri })
        for ((i, e) in expected.withIndex()) {
            val a = actual[i]
            val at = "$label library $i ${e.uri}"
            assertEquals("$at name", e.name, a.name)
            assertEquals("$at artist", e.artist, a.artist)
            assertEquals("$at isrc", e.isrc, a.isrc)
            assertEquals("$at duration", e.durationMs, a.durationMs)
            assertEquals("$at added", Instants.parse(e.addedAt), a.addedAt)
            assertEquals("$at weight", e.weight, a.weight, TOLERANCE)
            assertEquals("$at year", e.releaseYear, a.releaseYear)
        }
    }

    fun events(label: String, expected: List<EventRow>, actual: List<Event>) {
        assertEquals("$label event count", expected.size, actual.size)
        for ((i, e) in expected.withIndex()) {
            val a = actual[i]
            val at = "$label event $i ${e.uri}"
            assertEquals("$at uri", e.uri, a.uri)
            assertEquals("$at name", e.name, a.name)
            assertEquals("$at artist", e.artist, a.artist)
            assertEquals("$at kind", e.kind, a.kind)
            assertEquals("$at position", e.positionMs, a.positionMs)
            assertEquals("$at duration", e.durationMs, a.durationMs)
            assertEquals("$at at", Instants.parse(e.at), a.at)
        }
    }

    fun features(label: String, expected: List<FeaturesRow>, actual: List<Features>) {
        assertEquals("$label feature keys", expected.map { it.key }, actual.map { it.key })
        for ((i, e) in expected.withIndex()) {
            val a = actual[i]
            val at = "$label features ${e.key}"
            assertEquals("$at relaxed", e.relaxed, a.relaxed, 0.0)
            assertEquals("$at aggressive", e.aggressive, a.aggressive, 0.0)
            assertEquals("$at happy", e.happy, a.happy, 0.0)
            assertEquals("$at sad", e.sad, a.sad, 0.0)
            assertEquals("$at danceability", e.danceability, a.danceability, 0.0)
            assertEquals("$at acoustic", e.acoustic, a.acoustic, 0.0)
            assertEquals("$at electronic", e.electronic, a.electronic, 0.0)
            assertEquals("$at instrumental", e.instrumental, a.instrumental, 0.0)
        }
    }

    fun songMeta(label: String, expected: List<SongMetaRow>, actual: List<SongMeta>) {
        assertEquals("$label song meta uris", expected.map { it.uri }, actual.map { it.uri })
        for ((i, e) in expected.withIndex()) {
            val a = actual[i]
            val at = "$label song meta ${e.uri}"
            assertEquals("$at deezer", e.deezerId, a.deezerId)
            assertEquals("$at rank", e.rank, a.rank)
            assertEquals("$at year", e.year, a.year)
            assertEquals("$at checked", Instants.parse(e.checkedAt), a.checkedAt)
        }
    }

    fun mbid(label: String, expected: MbidRow, actual: MbidEntry) {
        assertEquals("$label recording", expected.recordingMbid, actual.recordingMbid)
        assertEquals("$label artist", expected.artistMbid, actual.artistMbid)
        assertEquals("$label artist name", expected.artistName, actual.artistName)
        assertEquals("$label updated", Instants.parse(expected.updatedAt), actual.updatedAt)
    }

    fun mbidRows(label: String, expected: List<MbidRow>, actual: List<MbidRow>) {
        assertEquals("$label mbid keys", expected.map { it.key }, actual.map { it.key })
        for ((i, e) in expected.withIndex()) {
            val a = actual[i]
            mbid("$label mbid ${e.key}", e, MbidEntry(a.recordingMbid, a.artistMbid, a.artistName, Instants.parse(a.updatedAt)))
        }
    }

    fun vector(label: String, expected: List<Float>, actual: FloatArray?) {
        assertArrayEquals(label, expected.toFloatArray(), actual ?: FloatArray(0), 0f)
        assertEquals("$label length", expected.size, actual?.size)
    }

    fun storedVector(label: String, expected: List<Float>, actual: FloatArray?) {
        vector(label, expected.map { Float16.round(it) }, actual)
    }

    fun point(label: String, expected: PointRow, actual: Point) {
        assertEquals("$label uri", expected.uri, actual.uri)
        assertEquals("$label name", expected.name, actual.name)
        assertEquals("$label artist", expected.artist, actual.artist)
        assertEquals("$label album", expected.album, actual.album)
        assertEquals("$label image", expected.imageUrl, actual.imageUrl)
        assertEquals("$label isrc", expected.isrc, actual.isrc)
        assertEquals("$label vector key", expected.vectorKey, actual.vectorKey)
        assertEquals("$label artist key", expected.artistKey, actual.artistKey)
        assertEquals("$label track key", expected.trackKey, actual.trackKey)
        assertEquals("$label library", expected.library, actual.library)
        assertEquals("$label value keys", expected.values.keys.sorted(), actual.values.keys.sorted())
        for ((key, value) in expected.values) assertEquals("$label $key", value, actual.values.getValue(key), TOLERANCE)
        assertEquals("$label year", expected.year, actual.year)
        assertEquals("$label heads", expected.heads, actual.heads)
        assertEquals("$label acoustic", expected.acoustic, actual.acoustic, TOLERANCE)
        assertEquals("$label electronic", expected.electronic, actual.electronic, TOLERANCE)
        assertEquals("$label audio", expected.audio, actual.audio, TOLERANCE)
    }

    fun picks(label: String, expected: List<PickRow>, actual: List<Pick>) {
        assertEquals("$label pick uris", expected.map { it.uri }, actual.map { it.point.uri })
        for ((i, e) in expected.withIndex()) {
            val a = actual[i]
            assertEquals("$label pick $i distance", e.distance, a.distance, TOLERANCE)
            assertEquals("$label pick $i score", e.score, a.score, TOLERANCE)
            assertEquals("$label pick $i failed", e.failed, a.failed)
        }
    }
}
