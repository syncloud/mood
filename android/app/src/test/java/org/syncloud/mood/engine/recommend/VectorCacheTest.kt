package org.syncloud.mood.engine.recommend

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.deezer.Artist
import org.syncloud.mood.engine.deezer.Track
import org.syncloud.mood.engine.log.RecordingLog
import org.syncloud.mood.engine.log.SilentLog
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.time.Instants
import java.io.File
import java.time.Instant

class VectorCacheTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val now = Instant.parse("2026-12-21T12:00:00Z")

    private fun immortal(id: Long, title: String, isrc: String, preview: String): Track =
        Track(id = id, title = title, isrc = isrc, preview = preview, artist = Artist(name = "Evanescence"))

    private fun embedder(): FakeEmbedder = FakeEmbedder(
        mutableMapOf(
            "preview:album" to floatArrayOf(1f, 0f),
            "preview:single" to floatArrayOf(0f, 1f),
            "preview:karaoke" to floatArrayOf(0.5f, 0.5f),
        ),
    )

    private fun open(): Database = Database.open(BundledSQLiteDriver(), File(folder.newFolder(), "mood.db").path, Dispatchers.IO, DIMENSION)

    @Test
    fun seedWithoutPreviewUsesAnotherDeezerVersion() = runBlocking {
        val cases = listOf(
            PreviewFallbackCase(
                name = "isrc hit has a preview",
                tracks = listOf(immortal(1, "My Immortal", "I1", "preview:album"), immortal(2, "My Immortal", "I2", "preview:single")),
                analysed = "preview:album",
                stored = listOf("spotify:track:s", "deezer:1"),
                missing = listOf("deezer:2"),
            ),
            PreviewFallbackCase(
                name = "isrc hit without preview falls back to a version with one",
                tracks = listOf(immortal(1, "My Immortal", "I1", ""), immortal(2, "My Immortal", "I2", "preview:single"), immortal(3, "My Immortal (Karaoke)", "I3", "preview:karaoke")),
                analysed = "preview:single",
                stored = listOf("spotify:track:s", "deezer:2"),
                missing = listOf("deezer:1", "deezer:3"),
            ),
            PreviewFallbackCase(
                name = "no version has a preview",
                tracks = listOf(immortal(1, "My Immortal", "I1", ""), immortal(2, "My Immortal", "I2", "")),
                missing = listOf("spotify:track:s", "deezer:1", "deezer:2"),
                failure = true,
            ),
            PreviewFallbackCase(
                name = "a bracketed version counts when it is the only one with a preview",
                tracks = listOf(immortal(1, "My Immortal", "I1", ""), immortal(3, "My Immortal (Karaoke)", "I3", "preview:karaoke")),
                analysed = "preview:karaoke",
                stored = listOf("spotify:track:s", "deezer:3"),
                missing = listOf("deezer:1"),
            ),
        )
        for (c in cases) {
            val db = open()
            try {
                val embed = embedder()
                val cache = VectorCache(db.vectors, FakeDeezer(tracks = c.tracks), embed, { now }, SilentLog)

                val v = cache.forSeed(Seed(uri = "spotify:track:s", name = "My Immortal", artist = "Evanescence", isrc = "I1"))

                if (c.analysed.isEmpty()) {
                    assertNull(c.name, v)
                } else {
                    assertArrayEquals(c.name, embed.vectors.getValue(c.analysed), v, 0f)
                }
                for (key in c.stored) assertNotNull("${c.name}: no vector under $key", db.vectors.get(key))
                for (key in c.missing) assertNull("${c.name}: unexpected vector under $key", db.vectors.get(key))
                assertEquals(c.name, c.failure, db.vectors.failedSince("spotify:track:s", Instants.ZERO))
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun candidateWithoutPreviewUsesAnotherDeezerVersion() = runBlocking {
        val db = open()
        try {
            val own = immortal(1, "My Immortal", "I1", "")
            val deezer = FakeDeezer(tracks = listOf(own, immortal(2, "My Immortal", "I2", "preview:single")))
            val cache = VectorCache(db.vectors, deezer, embedder(), { now }, SilentLog)

            assertNotNull(cache.forDeezer(own))

            for (key in listOf("deezer:1", "deezer:2")) assertNotNull("no vector under $key", db.vectors.get(key))
            val searches = deezer.searches.get()
            assertNotNull(cache.forDeezer(own))
            assertEquals("cached vector should need no search", searches, deezer.searches.get())
        } finally {
            db.close()
        }
    }

    @Test
    fun trackWithPreviewNeedsNoSearch() = runBlocking {
        val db = open()
        try {
            val track = immortal(1, "My Immortal", "I1", "preview:album")
            val deezer = FakeDeezer(tracks = listOf(track))
            val cache = VectorCache(db.vectors, deezer, embedder(), { now }, SilentLog)

            cache.forDeezer(track)

            assertEquals(0, deezer.searches.get())
        } finally {
            db.close()
        }
    }

    @Test
    fun anUnreadableFailureListStillAnalysesAndSaysSo() = runBlocking {
        val db = open()
        try {
            db.read { it.execSQL("ALTER TABLE vector_failures RENAME COLUMN failed_at TO lost_at") }
            val track = immortal(1, "My Immortal", "I1", "preview:album")
            val log = RecordingLog()
            val cache = VectorCache(db.vectors, FakeDeezer(tracks = listOf(track)), embedder(), { now }, log)

            val v = cache.forDeezer(track)

            assertArrayEquals(floatArrayOf(1f, 0f), v, 0f)
            val warning = log.at(RecordingLog.WARN).single()
            assertEquals("vector failure lookup failed, analysing again", warning.message)
            assertNotNull(warning.error)
        } finally {
            db.close()
        }
    }

    private companion object {
        const val DIMENSION = 2
    }
}
