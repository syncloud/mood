package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.EventKinds

object Signals {

    private const val POSITIVE_THRESHOLD = 0.3
    private const val NEGATIVE_THRESHOLD = -0.4
    private const val EARLY_SKIP_MS = 30000L

    fun weight(ev: Event): Double = when (ev.kind) {
        EventKinds.LIKE -> 1.0
        EventKinds.COMPLETE -> 0.3
        EventKinds.SKIP -> if (ev.positionMs < EARLY_SKIP_MS) -0.5 else -0.2
        EventKinds.DISLIKE -> -1.0
        EventKinds.UNLIKE -> -0.5
        else -> 0.0
    }

    fun apply(seeds: List<Seed>, events: List<Event>): SignalSplit {
        val byUri = HashMap<String, Seed>(seeds.size)
        val order = ArrayList<String>(seeds.size)
        for (s in seeds) {
            byUri[s.uri] = s
            order += s.uri
        }
        val totals = HashMap<String, Double>()
        val latest = HashMap<String, Event>()
        val eventOrder = mutableListOf<String>()
        for (ev in events) {
            if (ev.uri !in totals) eventOrder += ev.uri
            totals[ev.uri] = (totals[ev.uri] ?: 0.0) + weight(ev)
            latest[ev.uri] = ev
        }
        val negatives = mutableListOf<Seed>()
        for (uri in eventOrder) {
            val total = totals.getValue(uri)
            val ev = latest.getValue(uri)
            when {
                total <= NEGATIVE_THRESHOLD -> {
                    val seed = byUri[uri] ?: Seed(uri = uri, name = ev.name, artist = ev.artist)
                    negatives += seed.copy(weight = -total)
                    byUri.remove(uri)
                }
                total >= POSITIVE_THRESHOLD -> {
                    val known = byUri[uri]
                    val seed = known ?: Seed(uri = uri, name = ev.name, artist = ev.artist).also { order += uri }
                    byUri[uri] = seed.copy(weight = seed.weight + total)
                }
            }
        }
        val positives = ArrayList<Seed>(byUri.size)
        for (uri in order) {
            val s = byUri.remove(uri) ?: continue
            positives += s
        }
        return SignalSplit(positives.sortedWith { a, b -> Weights.compareDescending(a.weight, b.weight) }, negatives)
    }
}
