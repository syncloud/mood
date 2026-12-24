package org.syncloud.mood.engine.storage

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.syncloud.mood.engine.store.Database

class StorageMeter(private val db: Database) {

    private val state = MutableStateFlow<StorageStats?>(null)

    val stats: StateFlow<StorageStats?> = state.asStateFlow()

    suspend fun measure(): StorageStats {
        val measured = StorageStats(bytes = db.space.bytesOnDisk(), songs = db.vectors.count())
        state.value = measured
        return measured
    }
}
