package org.syncloud.mood.engine.cube

import kotlin.math.sqrt

object Selection {

    private const val NOVELTY_WEIGHT = 1.5
    private const val AUDIO_WEIGHT = 0.15

    fun distance(p: Point, axes: List<Axis>): Double? {
        var sum = 0.0
        for (a in axes) {
            val v = Satisfy.coordinate(p, a) ?: return null
            val d = v - Clamp.unit(a.value)
            sum += weight(a.key) * d * d
        }
        return sqrt(sum)
    }

    fun select(points: List<Point>, axes: List<Axis>, blocked: Set<String>, limit: Int, perArtist: Int): List<Pick> {
        val picks = ArrayList<Pick>(points.size)
        for (p in points) {
            if (p.uri in blocked) continue
            val d = distance(p, axes) ?: continue
            picks += Pick(p, d, d - AUDIO_WEIGHT * p.audio, Satisfy.failures(p, axes))
        }
        val ordered = picks.sortedWith { a, b ->
            val failed = a.failed.compareTo(b.failed)
            if (failed != 0) return@sortedWith failed
            val score = FloatOrder.compare(a.score, b.score)
            if (score != 0) return@sortedWith score
            a.point.uri.compareTo(b.point.uri)
        }
        val artists = HashMap<String, Int>()
        val tracks = HashSet<String>()
        val out = ArrayList<Pick>(minOf(limit, ordered.size))
        for (pk in ordered) {
            if (out.size >= limit) break
            val count = artists[pk.point.artistKey] ?: 0
            if (count >= perArtist || pk.point.trackKey in tracks) continue
            artists[pk.point.artistKey] = count + 1
            tracks += pk.point.trackKey
            out += pk
        }
        return out
    }

    private fun weight(key: String): Double = if (key == AxisKeys.NOVELTY) NOVELTY_WEIGHT else 1.0
}
