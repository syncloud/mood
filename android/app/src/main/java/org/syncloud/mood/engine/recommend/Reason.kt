package org.syncloud.mood.engine.recommend

object Reason {

    fun of(c: Candidate): String {
        val parts = mutableListOf<String>()
        if (c.seeds.isNotEmpty()) {
            var part = "Similar to ${c.seeds[0]} (${c.via})"
            if (c.seeds.size > 1) part += " and ${c.seeds.size - 1} more"
            parts += part
        }
        if (c.vector != null && c.audioLabel.isNotEmpty()) {
            parts += "sounds ${TwoDecimals.format(c.audio)} like ${c.audioLabel}"
        }
        return parts.joinToString(" · ")
    }
}
