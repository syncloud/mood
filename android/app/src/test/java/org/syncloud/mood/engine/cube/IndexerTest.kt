package org.syncloud.mood.engine.cube

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.cube.CubeFixtures.NOW
import org.syncloud.mood.engine.cube.CubeFixtures.putVector
import org.syncloud.mood.engine.model.Features
import org.syncloud.mood.engine.store.Database

class IndexerTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val opened = mutableListOf<Database>()

    @After
    fun close() = runBlocking {
        opened.forEach { it.close() }
    }

    private suspend fun dbWithVectors(count: Int): Database {
        val db = CubeFixtures.open(folder).also { opened += it }
        repeat(count) { putVector(db, "deezer:$it", 0.5f, 0.5f) }
        return db
    }

    @Test
    fun sixtyFourVectorsGoToTheHeadsInOneBatch() = runBlocking {
        val db = dbWithVectors(64)
        val heads = FakeHeads()

        val done = Indexer(db.vectors, db.features, heads) { NOW }.index(List(64) { "deezer:$it" }, mutableMapOf())

        assertEquals(64, done)
        assertEquals(listOf(64), heads.batches)
        assertEquals(64, db.features.all().size)
    }

    @Test
    fun theSixtyFifthVectorStartsASecondBatch() = runBlocking {
        val db = dbWithVectors(65)
        val heads = FakeHeads()
        val known = mutableMapOf<String, Features>()

        val done = Indexer(db.vectors, db.features, heads) { NOW }.index(List(65) { "deezer:$it" }, known)

        assertEquals(65, done)
        assertEquals(listOf(64, 1), heads.batches)
        assertEquals(65, db.features.all().size)
        assertEquals(65, known.size)
        assertEquals("deezer:64", db.features.all().getValue("deezer:64").key)
    }

    @Test
    fun knownDuplicateEmptyAndUnanalysedKeysAreSkipped() = runBlocking {
        val db = dbWithVectors(2)
        val heads = FakeHeads()
        val known = mutableMapOf("deezer:0" to Features(key = "deezer:0"))

        val done = Indexer(db.vectors, db.features, heads) { NOW }.index(listOf("deezer:0", "deezer:1", "deezer:1", "", "deezer:missing"), known)

        assertEquals(1, done)
        assertEquals(listOf(1), heads.batches)
        assertEquals(setOf("deezer:1"), db.features.all().keys)
    }
}
