package org.syncloud.mood.cube

import org.syncloud.mood.engine.cube.Dimension

object DefaultDimensions {

    val ALL: List<Dimension> = listOf(
        Dimension("energy", "Calm", "Energetic"),
        Dimension("mood", "Melancholic", "Happy"),
        Dimension("novelty", "Known", "New"),
        Dimension("electronic", "Acoustic", "Electronic"),
        Dimension("instrumental", "Vocal", "Instrumental"),
        Dimension("obscurity", "Mainstream", "Niche"),
        Dimension("era", "Retro", "Modern"),
    )

    private val SHORT_NAMES = mapOf(
        "energy" to "ENERGY",
        "mood" to "MOOD",
        "novelty" to "DISCOVERY",
        "electronic" to "SOUND",
        "instrumental" to "VOCALS",
        "obscurity" to "POPULARITY",
        "era" to "ERA",
    )

    fun shortName(key: String): String = SHORT_NAMES[key] ?: key.uppercase()
}
