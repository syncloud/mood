package org.syncloud.mood.cube

object LabelLayout {

    const val EDGE = 0.08f
    const val TEXT_SP = 10f
    const val LETTER_SPACING_EM = 0.16f
    const val PAD_X_EM = 0.95f
    const val PAD_Y_EM = 0.5f
    const val MAX_SIZE = 2048
    private const val SIZE_STEP = 64

    fun textureSize(layout: CubeLayout): Int {
        val wanted = (2f * layout.half).toInt().coerceAtLeast(SIZE_STEP)
        return (((wanted + SIZE_STEP - 1) / SIZE_STEP) * SIZE_STEP).coerceAtMost(MAX_SIZE)
    }

    fun place(labels: SideLabelSet, size: Int, textPx: Float, measure: (String) -> TextExtent): List<WordPlacement> {
        val low = EDGE * size
        val high = (1f - EDGE) * size
        val middle = size / 2f
        val padX = PAD_X_EM * textPx
        val padY = PAD_Y_EM * textPx
        fun pill(word: String, anchorX: Float, anchorY: Float, alignX: Float, alignY: Float): WordPlacement {
            val text = word.uppercase()
            val extent = measure(text)
            val width = extent.width + 2f * padX
            val height = extent.height + 2f * padY
            val left = anchorX - width * alignX
            val top = anchorY - height * alignY
            return WordPlacement(
                text = text,
                left = left,
                top = top,
                width = width,
                height = height,
                textX = left + padX,
                baselineY = top + padY + extent.baseline,
            )
        }
        return listOf(
            pill(labels.left, low, middle, alignX = 0f, alignY = 0.5f),
            pill(labels.right, high, middle, alignX = 1f, alignY = 0.5f),
            pill(labels.bottom, middle, high, alignX = 0.5f, alignY = 1f),
            pill(labels.top, middle, low, alignX = 0.5f, alignY = 0f),
        )
    }
}
