package org.syncloud.mood.engine.recommend

object TasteScore {

    private const val LABEL = "your taste"

    fun of(c: Candidate, taste: Taste): Double? {
        if (taste.empty()) return Score.of(0.0, c.votes, c.popularity)
        val v = c.vector ?: return null
        c.audio = taste.audio(v)
        c.audioLabel = LABEL
        return Score.of(c.audio, c.votes, c.popularity)
    }
}
