package org.syncloud.mood.engine.storage

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.syncloud.mood.engine.store.Database
import java.io.File
import java.time.Instant

class StorageMeterTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun countsTheDatabaseWithItsWalAndSharedMemoryAndTheAnalysedSongs() = runBlocking {
        val path = File(folder.root, "mood.db").path
        val db = Database.open(BundledSQLiteDriver(), path, Dispatchers.IO, 3)
        try {
            val meter = StorageMeter(db)
            assertNull(meter.stats.value)
            for (key in listOf("spotify:track:a", "deezer:1", "deezer:2")) db.vectors.put(key, "m", floatArrayOf(1f, 0f, 0f), Instant.EPOCH)

            val stats = meter.measure()

            assertTrue("the write-ahead log holds the new rows", File("$path-wal").length() > 0)
            assertEquals(StorageStats(listOf("", "-wal", "-shm").sumOf { File(path + it).length() }, 3), stats)
            assertEquals(stats, meter.stats.value)
        } finally {
            db.close()
        }
    }
}
