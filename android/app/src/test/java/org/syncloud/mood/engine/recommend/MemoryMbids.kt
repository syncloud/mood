package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.model.MbidEntry

class MemoryMbids : MbidCache {

    val entries = mutableMapOf<String, MbidEntry>()
    var readFailure: Exception? = null

    override suspend fun get(key: String): MbidEntry? {
        readFailure?.let { throw it }
        return entries[key]
    }

    override suspend fun put(key: String, entry: MbidEntry) {
        entries[key] = entry
    }
}
