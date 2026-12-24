package org.syncloud.mood.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES30
import android.opengl.GLUtils
import org.syncloud.mood.cube.FaceSurface
import org.syncloud.mood.cube.KeyedCache
import org.syncloud.mood.cube.LabelKey
import org.syncloud.mood.cube.LabelLayout
import org.syncloud.mood.cube.PillStyle
import org.syncloud.mood.cube.TextExtent

class LabelTextures(private val anisotropy: Float) {

    private val cache = KeyedCache<LabelKey, Int>(create = ::upload, release = ::delete)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        letterSpacing = LabelLayout.LETTER_SPACING_EM
        color = PillStyle.TEXT_COLOUR
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = PillStyle.FILL_COLOUR
    }
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = PillStyle.OUTLINE_COLOUR
    }
    private val pill = RectF()

    fun key(surface: FaceSurface, size: Int, textPx: Float): LabelKey =
        LabelKey(surface.face, surface.labels, size, textPx.toInt())

    fun prepare(keys: List<LabelKey>): Int = cache.retain(keys, BUDGET_PER_FRAME)

    fun texture(key: LabelKey): Int? = cache.get(key)

    fun forget() {
        cache.forget()
    }

    private fun upload(key: LabelKey): Int {
        val bitmap = Bitmap.createBitmap(key.size, key.size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val textPx = key.textPx.toFloat()
        paint.textSize = textPx
        outline.strokeWidth = (textPx * PillStyle.OUTLINE_EM).coerceAtLeast(1f)
        val metrics = paint.fontMetrics
        val trailing = LabelLayout.LETTER_SPACING_EM * textPx
        val measure: (String) -> TextExtent = { text ->
            TextExtent(paint.measureText(text) - trailing, metrics.descent - metrics.ascent, -metrics.ascent)
        }
        LabelLayout.place(key.labels, key.size, textPx, measure).forEach { word ->
            val inset = outline.strokeWidth / 2f
            pill.set(word.left + inset, word.top + inset, word.right - inset, word.bottom - inset)
            val radius = pill.height() / 2f
            canvas.drawRoundRect(pill, radius, radius, fill)
            canvas.drawRoundRect(pill, radius, radius, outline)
            canvas.drawText(word.text, word.textX, word.baselineY, paint)
        }
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, ids[0])
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        if (anisotropy > 1f) GLES30.glTexParameterf(GLES30.GL_TEXTURE_2D, TEXTURE_MAX_ANISOTROPY, anisotropy)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        bitmap.recycle()
        return ids[0]
    }

    private fun delete(texture: Int) {
        GLES30.glDeleteTextures(1, intArrayOf(texture), 0)
    }

    companion object {
        const val TEXTURE_MAX_ANISOTROPY = 0x84FE
        const val MAX_ANISOTROPY = 0x84FF
        private const val BUDGET_PER_FRAME = 2
    }
}
