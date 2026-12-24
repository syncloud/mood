package org.syncloud.mood.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import org.syncloud.mood.engine.storage.StorageStats
import java.util.Locale

class StorageTextTest {

    @Test
    fun sizeAndSongCountReadNaturally() {
        listOf(
            StorageTextCase(StorageStats(18_000_000, 4120), Locale.US, "18 MB · 4,120 songs analysed"),
            StorageTextCase(StorageStats(18_499_999, 4120), Locale.US, "18 MB · 4,120 songs analysed"),
            StorageTextCase(StorageStats(4_200_000, 1), Locale.US, "4.2 MB · 1 song analysed"),
            StorageTextCase(StorageStats(300_000, 0), Locale.US, "0.3 MB · 0 songs analysed"),
            StorageTextCase(StorageStats(1_234_567_890, 12), Locale.US, "1,235 MB · 12 songs analysed"),
            StorageTextCase(StorageStats(4_200_000, 4120), Locale.GERMANY, "4,2 MB · 4.120 songs analysed"),
        ).forEach { case ->
            assertEquals(case.text, StorageText.of(case.stats, case.locale))
        }
    }
}
