package org.syncloud.mood.engine.cube

object Years {

    fun earliest(vararg years: Int): Int {
        var earliest = 0
        for (y in years) {
            if (y > 0 && (earliest == 0 || y < earliest)) earliest = y
        }
        return earliest
    }
}
