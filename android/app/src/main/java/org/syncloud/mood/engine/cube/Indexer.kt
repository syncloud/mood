package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.model.Features
import org.syncloud.mood.engine.store.FeaturesTable
import org.syncloud.mood.engine.store.VectorsTable
import java.time.Instant

class Indexer(
    private val vectors: VectorsTable,
    private val features: FeaturesTable,
    private val heads: HeadsApi,
    private val now: () -> Instant,
) {

    suspend fun index(keys: List<String>, known: MutableMap<String, Features>): Int {
        val seen = HashSet<String>(keys.size)
        val missing = mutableListOf<String>()
        val found = mutableListOf<FloatArray>()
        for (key in keys) {
            if (key.isEmpty() || !seen.add(key)) continue
            if (key in known) continue
            val v = vectors.get(key) ?: continue
            missing += key
            found += v
        }
        var done = 0
        var start = 0
        while (start < found.size) {
            val end = minOf(start + HEADS_BATCH, found.size)
            val scores = heads.heads(found.subList(start, end))
            val batch = scores.mapIndexed { i, s ->
                Features(
                    key = missing[start + i],
                    relaxed = s.relaxed,
                    aggressive = s.aggressive,
                    happy = s.happy,
                    sad = s.sad,
                    danceability = s.danceability,
                    acoustic = s.acoustic,
                    electronic = s.electronic,
                    instrumental = s.instrumental,
                )
            }
            features.put(batch, now())
            for (f in batch) known[f.key] = f
            done += batch.size
            start += HEADS_BATCH
        }
        return done
    }

    private companion object {
        const val HEADS_BATCH = 64
    }
}
