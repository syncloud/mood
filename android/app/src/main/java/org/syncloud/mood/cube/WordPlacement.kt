package org.syncloud.mood.cube

data class WordPlacement(
    val text: String,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val textX: Float,
    val baselineY: Float,
) {
    val right: Float
        get() = left + width
    val bottom: Float
        get() = top + height
}
