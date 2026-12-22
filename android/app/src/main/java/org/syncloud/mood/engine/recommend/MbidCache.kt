package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.model.MbidEntry

interface MbidCache {
    suspend fun get(key: String): MbidEntry?
    suspend fun put(key: String, entry: MbidEntry)
}
