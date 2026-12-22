package org.syncloud.mood.engine.golden.world

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.EventKinds
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.SettingKeys
import org.syncloud.mood.engine.time.Instants
import java.io.File

class StoreGoldenTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val fixture = WorldFiles.load("store.json", StoreFixture.serializer())

    @Test
    fun readsEveryTableOfTheRecordedDatabase() = runBlocking {
        assertTrue(fixture.library.isNotEmpty() && fixture.pool.isNotEmpty() && fixture.events.isNotEmpty() && fixture.schema.isNotEmpty())
        val db = openCopy()
        try {
            for (kv in fixture.settings) assertEquals("setting ${kv.key}", kv.value, db.settings.get(kv.key))
            val token = db.tokens.load()
            assertEquals("token found", fixture.tokenFound, token != null)
            assertEquals("access token", fixture.token.accessToken, token?.accessToken)
            assertEquals("refresh token", fixture.token.refreshToken, token?.refreshToken)
            assertEquals("token expiry", Instants.parse(fixture.token.expiresAt), token?.expiresAt)
            for (v in fixture.vectors) {
                val found = db.vectors.get(v.key)
                if (v.missing) assertNull("vector ${v.key}", found) else WorldAssert.vector("vector ${v.key}", v.vector, found)
            }
            for (f in fixture.failedSince) {
                assertEquals("failed ${f.key} since ${f.since}", f.failed, db.vectors.failedSince(f.key, Instants.parse(f.since)))
            }
            WorldAssert.library("store", fixture.library, db.library.all())
            WorldAssert.events("store", fixture.events, db.events.all())
            WorldAssert.recommendations("store", fixture.recommendations, db.recommendations.all())
            WorldAssert.features("store", fixture.features, db.features.all().values.sortedBy { it.key })
            WorldAssert.pool("store", fixture.pool, db.pool.all())
            assertEquals("pool count", fixture.poolCount, db.pool.all().size)
            WorldAssert.songMeta("store", fixture.songMeta, db.songMeta.all().values.sortedBy { it.uri })
            for (m in fixture.mbids) {
                val entry = db.mbids.get(m.key)
                if (!m.found) {
                    assertNull("mbid ${m.key}", entry)
                    continue
                }
                assertNotNull("mbid ${m.key}", entry)
                WorldAssert.mbid("mbid ${m.key}", m, entry!!)
            }
            assertEquals("recorded schema", fixture.schema, Rows.schema(db))
        } finally {
            db.close()
        }
    }

    @Test
    fun aFreshDatabaseHasTheRecordedSchema() = runBlocking {
        val db = Database.open(BundledSQLiteDriver(), File(folder.root, "fresh.db").path, Dispatchers.IO, WorldFiles.DIMENSION)
        try {
            assertEquals(fixture.schema, Rows.schema(db))
        } finally {
            db.close()
        }
    }

    @Test
    fun writesIntoTheRecordedDatabaseSurviveAReopen() = runBlocking {
        val path = File(folder.root, "mood.db")
        WorldFiles.copyDatabase(path)
        val at = Instants.parse("2026-12-21T12:30:00Z")
        val added = Event("spotify:track:kotlin", "Kotlin Song", "Kotlin Band", EventKinds.LIKE, 1000, 200000, at)
        val first = Database.open(BundledSQLiteDriver(), path.path, Dispatchers.IO, WorldFiles.DIMENSION)
        try {
            first.events.add(listOf(added))
            first.settings.set(SettingKeys.LAST_ERROR, "")
        } finally {
            first.close()
        }
        val second = Database.open(BundledSQLiteDriver(), path.path, Dispatchers.IO, WorldFiles.DIMENSION)
        try {
            val events = second.events.all()
            assertEquals(fixture.events.size + 1, events.size)
            assertEquals(added, events.last())
            assertEquals("", second.settings.get(SettingKeys.LAST_ERROR))
            assertEquals(fixture.settings.first { it.key == SettingKeys.CLIENT_ID }.value, second.settings.get(SettingKeys.CLIENT_ID))
            assertEquals(fixture.poolCount, second.pool.all().size)
        } finally {
            second.close()
        }
    }

    private fun openCopy(): Database {
        val path = File(folder.root, "mood.db")
        WorldFiles.copyDatabase(path)
        return Database.open(BundledSQLiteDriver(), path.path, Dispatchers.IO, WorldFiles.DIMENSION)
    }
}
