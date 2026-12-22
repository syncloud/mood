package org.syncloud.mood.engine.cube

object Dimensions {

    val ALL: List<Dimension> = listOf(
        Dimension(AxisKeys.ENERGY, "Calm", "Energetic"),
        Dimension(AxisKeys.MOOD, "Melancholic", "Happy"),
        Dimension(AxisKeys.NOVELTY, "Known", "New"),
        Dimension(AxisKeys.ELECTRONIC, "Acoustic", "Electronic"),
        Dimension(AxisKeys.INSTRUMENTAL, "Vocal", "Instrumental"),
        Dimension(AxisKeys.OBSCURITY, "Mainstream", "Niche"),
        Dimension(AxisKeys.ERA, "Retro", "Modern"),
    )

    fun byKey(key: String): Dimension? = ALL.firstOrNull { it.key == key }
}
