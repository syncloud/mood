package org.syncloud.mood.engine.recommend

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

object TwoDecimals {

    fun format(value: Double): String {
        if (value.isNaN()) return "NaN"
        if (value.isInfinite()) return if (value > 0) "+Inf" else "-Inf"
        val text = BigDecimal(abs(value)).setScale(2, RoundingMode.HALF_EVEN).toPlainString()
        val negative = value < 0 || (value == 0.0 && 1.0 / value < 0)
        return if (negative) "-$text" else text
    }
}
