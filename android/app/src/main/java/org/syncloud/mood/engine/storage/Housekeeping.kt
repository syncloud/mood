package org.syncloud.mood.engine.storage

import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.engine.model.EventKinds
import org.syncloud.mood.engine.recommend.Options
import org.syncloud.mood.engine.store.Database
import org.syncloud.mood.engine.store.FileSpace
import org.syncloud.mood.engine.store.SettingKeys
import java.io.File
import java.time.Instant

class Housekeeping(
    private val db: Database,
    private val options: Options,
    private val meter: StorageMeter,
    private val freeBytes: (File) -> Long,
    private val log: EngineLog,
) {

    suspend fun clean(at: Instant, runId: String) {
        val pool = db.pool.prune(at.minus(options.poolMaxAge), options.poolMaxRows)
        val recommendations = db.recommendations.keepRun(runId, at.minus(options.recommendationMaxAge))
        val events = db.events.prune(LISTENING, at.minus(options.playEventMaxAge))
        val failures = db.vectors.pruneFailures(at.minus(options.failureMaxAge))
        val mbids = db.mbids.prune(at.minus(options.mbidMaxAge))
        val vectors = db.vectors.keepCached(options.analysisCacheRows)
        val features = db.features.keepCached(options.analysisCacheRows)
        val songMeta = db.songMeta.keepCached(options.analysisCacheRows)
        log.info(
            "storage pruned",
            "pool", pool,
            "recommendations", recommendations,
            "events", events,
            "failures", failures,
            "mbids", mbids,
            "vectors", vectors,
            "features", features,
            "songMeta", songMeta,
        )
        convertVectors()
        rebuildOnce()
        val pages = db.space.releaseFreePages()
        val stats = meter.measure()
        log.info("storage compacted", "pages", pages, "bytes", stats.bytes, "songs", stats.songs)
    }

    private suspend fun convertVectors() {
        if (db.settings.get(SettingKeys.VECTOR_FORMAT) == VECTORS_FLOAT16) return
        var converted = 0L
        do {
            val batch = db.vectors.convertSingles(options.vectorConversionBatch)
            converted += batch
        } while (batch > 0)
        db.settings.set(SettingKeys.VECTOR_FORMAT, VECTORS_FLOAT16)
        log.info("vectors stored as float16", "converted", converted)
    }

    private suspend fun rebuildOnce() {
        if (db.settings.get(SettingKeys.DATABASE_LAYOUT) == LAYOUT) return
        if (!laidOut()) {
            val needed = db.space.databaseBytes() + options.vacuumReserveBytes
            val free = freeBytes(db.space.file)
            if (free < needed) {
                log.warn("not enough free space to rebuild the database, trying again after the next run", "free", free, "needed", needed)
                return
            }
            db.space.rebuild()
            check(laidOut()) { "after VACUUM auto_vacuum is ${db.space.autoVacuum()} and the page size ${db.space.pageSize()}, want $LAYOUT" }
            log.info("database rebuilt with incremental vacuum", "bytes", db.space.databaseBytes(), "pageSize", Database.PAGE_SIZE)
        }
        db.settings.set(SettingKeys.DATABASE_LAYOUT, LAYOUT)
    }

    private suspend fun laidOut(): Boolean =
        db.space.autoVacuum() == FileSpace.AUTO_VACUUM_INCREMENTAL && db.space.pageSize() == Database.PAGE_SIZE

    companion object {
        const val VECTORS_FLOAT16 = "float16"
        const val LAYOUT = "incremental/${Database.PAGE_SIZE}"
        private val LISTENING = listOf(EventKinds.PLAY, EventKinds.COMPLETE, EventKinds.SKIP)
    }
}
