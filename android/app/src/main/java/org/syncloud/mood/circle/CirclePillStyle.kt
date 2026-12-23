package org.syncloud.mood.circle

data class CirclePillStyle(
    val padX: Float = 0f,
    val padY: Float = 0f,
    val gap: Float = 0f,
) {
    companion object {
        const val TEXT_SP = 9f
        const val PAD_X_EM = 0.8f
        const val PAD_Y_EM = 0.4f

        fun of(textPx: Float, gap: Float): CirclePillStyle = CirclePillStyle(PAD_X_EM * textPx, PAD_Y_EM * textPx, gap)
    }
}
