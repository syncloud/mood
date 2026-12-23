package org.syncloud.mood.engine.cube

object Normalization {

    private const val ERA_START = 1960
    private const val MODERN_YEARS = 15
    private val rankedKeys = listOf(AxisKeys.ENERGY, AxisKeys.MOOD, AxisKeys.ELECTRONIC, AxisKeys.INSTRUMENTAL)

    fun normalize(raw: List<Map<String, Double>>, currentYear: Int): List<MutableMap<String, Double>> {
        val out = raw.map { r ->
            val values = HashMap<String, Double>()
            r[AxisKeys.NOVELTY]?.let { values[AxisKeys.NOVELTY] = Clamp.unit(it) }
            r[AxisKeys.ERA]?.let { values[AxisKeys.ERA] = eraValue(it.toInt(), currentYear) }
            values
        }
        for (key in rankedKeys) spread(raw, out, key, invert = false)
        spread(raw, out, AxisKeys.OBSCURITY, invert = true)
        return out
    }

    fun eraValue(year: Int, currentYear: Int): Double {
        val span = currentYear - ERA_START
        if (span <= 0) return 1.0
        return Clamp.unit((year - ERA_START).toDouble() / span.toDouble())
    }

    fun modern(year: Int, currentYear: Int): Boolean = year > 0 && year >= currentYear - MODERN_YEARS

    private fun spread(raw: List<Map<String, Double>>, out: List<MutableMap<String, Double>>, key: String, invert: Boolean) {
        val index = mutableListOf<Int>()
        val values = mutableListOf<Double>()
        for ((i, r) in raw.withIndex()) {
            val v = r[key] ?: continue
            index += i
            values += v
        }
        val ranks = Percentiles.of(values)
        for ((j, i) in index.withIndex()) {
            out[i][key] = if (invert) 1 - ranks[j] else ranks[j]
        }
    }
}
