package org.syncloud.mood.engine.cube

object Satisfy {

    private const val HIGH = 0.6
    private const val LOW = 0.4
    private const val NOVELTY_NEW_FLOOR = 0.75
    private const val NOVELTY_KNOWN_CEILING = 0.25

    fun binary(axis: Axis): Boolean = axis.value == 0.0 || axis.value == 1.0

    fun coordinate(p: Point, axis: Axis): Double? {
        if (axis.key == AxisKeys.ELECTRONIC && binary(axis)) {
            if (!p.heads) return null
            if (axis.value == 0.0) return (1 - p.acoustic + p.electronic) / 2
            return (1 + p.electronic - p.acoustic) / 2
        }
        return p.values[axis.key]
    }

    fun satisfies(p: Point, axis: Axis): Boolean {
        if (axis.key == AxisKeys.ELECTRONIC && binary(axis)) {
            if (!p.heads) return false
            if (axis.value == 0.0) return p.acoustic >= HIGH
            return p.electronic >= HIGH
        }
        if (axis.key == AxisKeys.ERA && axis.value == 1.0) return p.modern
        val v = coordinate(p, axis) ?: return false
        var high = HIGH
        var low = LOW
        if (axis.key == AxisKeys.NOVELTY) {
            high = NOVELTY_NEW_FLOOR
            low = NOVELTY_KNOWN_CEILING
        }
        if (axis.value == 1.0) return v >= high
        return v <= low
    }

    fun failures(p: Point, axes: List<Axis>): Int = axes.count { binary(it) && !satisfies(p, it) }

    fun tally(picks: List<Pick>): Tally {
        var exact = 0
        var relaxed = 0
        for (pk in picks) {
            if (pk.failed == 0) exact++
            relaxed = maxOf(relaxed, pk.failed)
        }
        return Tally(exact, relaxed)
    }
}
