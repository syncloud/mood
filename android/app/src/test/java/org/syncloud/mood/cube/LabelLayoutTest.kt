package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelLayoutTest {

    private val size = 1000
    private val textPx = 20f
    private val labels = SideLabelSet(left = "Calm", right = "Energetic", bottom = "Acoustic", top = "Electronic")
    private val measure: (String) -> TextExtent = { text -> TextExtent(text.length * 10f, 24f, 18f) }
    private val words = LabelLayout.place(labels, size, textPx, measure)
    private val padX = LabelLayout.PAD_X_EM * textPx
    private val padY = LabelLayout.PAD_Y_EM * textPx

    private fun word(text: String): WordPlacement = words.first { it.text == text }

    @Test
    fun wordsAreCapitalised() {
        assertEquals(listOf("CALM", "ENERGETIC", "ACOUSTIC", "ELECTRONIC"), words.map { it.text })
    }

    @Test
    fun pillsWrapTheTextWithPadding() {
        val calm = word("CALM")

        assertEquals(40f + 2 * padX, calm.width, 0.001f)
        assertEquals(24f + 2 * padY, calm.height, 0.001f)
        assertEquals(calm.left + padX, calm.textX, 0.001f)
        assertEquals(calm.top + padY + 18f, calm.baselineY, 0.001f)
    }

    @Test
    fun pillsKeepTheSideAnchors() {
        assertEquals(80f, word("CALM").left, 0.001f)
        assertEquals(500f, (word("CALM").top + word("CALM").bottom) / 2f, 0.001f)
        assertEquals(920f, word("ENERGETIC").right, 0.001f)
        assertEquals(920f, word("ACOUSTIC").bottom, 0.001f)
        assertEquals(500f, (word("ACOUSTIC").left + word("ACOUSTIC").right) / 2f, 0.001f)
        assertEquals(80f, word("ELECTRONIC").top, 0.001f)
    }

    @Test
    fun pillsStayInsideTheFace() {
        words.forEach { w ->
            assertTrue(w.left >= 0f && w.right <= size.toFloat())
            assertTrue(w.top >= 0f && w.bottom <= size.toFloat())
        }
    }

    @Test
    fun textureMatchesTheFaceOnScreenPixelForPixel() {
        assertEquals(1152, LabelLayout.textureSize(CubeLayout(610f, 1300f, 560f)))
        assertEquals(64, LabelLayout.textureSize(CubeLayout(0f, 0f, 5f)))
        assertEquals(LabelLayout.MAX_SIZE, LabelLayout.textureSize(CubeLayout(0f, 0f, 3000f)))
    }
}
