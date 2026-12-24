package org.syncloud.mood.engine.cube

object Percentiles {

    fun of(values: List<Double>): DoubleArray {
        val n = values.size
        val out = DoubleArray(n)
        if (n == 0) return out
        if (n == 1) {
            out[0] = 0.5
            return out
        }
        val order = (0 until n).sortedWith { a, b -> FloatOrder.compare(values[a], values[b]) }
        var i = 0
        while (i < n) {
            var j = i
            while (j + 1 < n && values[order[j + 1]] == values[order[i]]) j++
            val rank = (i + j).toDouble() / 2 / (n - 1).toDouble()
            for (k in i..j) out[order[k]] = rank
            i = j + 1
        }
        return out
    }
}
