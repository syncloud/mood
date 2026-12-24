package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.model.InvalidRequestException

object AxesValidation {

    fun validate(axes: List<Axis>) {
        if (axes.isEmpty()) throw InvalidRequestException("axes are required")
        if (axes.size > Dimensions.ALL.size) throw InvalidRequestException("at most ${Dimensions.ALL.size} axes")
        val seen = HashSet<String>()
        for (a in axes) {
            if (Dimensions.byKey(a.key) == null) throw InvalidRequestException("unknown axis ${quote(a.key)}")
            if (!seen.add(a.key)) throw InvalidRequestException("axis ${quote(a.key)} given twice")
            if (a.value.isNaN() || a.value < 0 || a.value > 1) throw InvalidRequestException("${a.key} must be between 0 and 1")
        }
    }

    private fun quote(text: String): String = "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}
