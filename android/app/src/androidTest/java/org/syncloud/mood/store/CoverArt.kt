package org.syncloud.mood.store

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import org.syncloud.mood.catalogue.Album
import java.io.ByteArrayOutputStream
import java.util.Random

class CoverArt(private val size: Int) {

    private val cache = HashMap<Int, Bitmap>()

    fun bitmap(album: Album): Bitmap = synchronized(cache) { cache.getOrPut(album.number) { draw(album) } }

    fun png(album: Album): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap(album).compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    private fun draw(album: Album): Bitmap {
        val random = Random(album.number * SEED + album.year)
        val hue = random.nextFloat() * 360f
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val s = size.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, s, s, colour(hue, 0.55f, 0.9f), colour(hue + 40 + random.nextFloat() * 60, 0.75f, 0.3f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, s, s, paint)
        paint.shader = null
        when (album.number % MOTIFS) {
            0 -> rings(canvas, paint, s, hue, random)
            1 -> horizon(canvas, paint, s, hue, random)
            2 -> bands(canvas, paint, s, hue, random)
            3 -> bubbles(canvas, paint, s, hue, random)
            else -> dots(canvas, paint, s, hue, random)
        }
        return bitmap
    }

    private fun rings(canvas: Canvas, paint: Paint, s: Float, hue: Float, random: Random) {
        paint.style = Paint.Style.STROKE
        val cx = s * (0.3f + 0.4f * random.nextFloat())
        val cy = s * (0.3f + 0.4f * random.nextFloat())
        for (i in 1..8) {
            paint.strokeWidth = s * (0.01f + 0.03f * random.nextFloat())
            paint.color = colour(hue + 180, 0.4f, 1f, 90 + random.nextInt(120))
            canvas.drawCircle(cx, cy, s * 0.07f * i, paint)
        }
        paint.style = Paint.Style.FILL
    }

    private fun horizon(canvas: Canvas, paint: Paint, s: Float, hue: Float, random: Random) {
        paint.color = colour(hue + 20, 0.7f, 1f, 230)
        canvas.drawCircle(s * 0.5f, s * (0.45f + 0.1f * random.nextFloat()), s * 0.22f, paint)
        for (i in 0 until 6) {
            paint.color = colour(hue + 200, 0.5f, 0.25f + 0.05f * i, 255)
            val top = s * (0.6f + i * 0.07f)
            canvas.drawRect(0f, top, s, top + s * 0.07f, paint)
        }
    }

    private fun bands(canvas: Canvas, paint: Paint, s: Float, hue: Float, random: Random) {
        canvas.save()
        canvas.rotate(-30f + 60f * random.nextFloat(), s / 2, s / 2)
        for (i in -4..8) {
            paint.color = colour(hue + i * 25, 0.6f, 0.95f, 60 + random.nextInt(140))
            val left = i * s * 0.16f
            canvas.drawRect(left, -s, left + s * (0.05f + 0.08f * random.nextFloat()), 2 * s, paint)
        }
        canvas.restore()
    }

    private fun bubbles(canvas: Canvas, paint: Paint, s: Float, hue: Float, random: Random) {
        repeat(14) {
            paint.color = colour(hue + random.nextInt(120) - 60, 0.5f, 1f, 50 + random.nextInt(120))
            canvas.drawCircle(s * random.nextFloat(), s * random.nextFloat(), s * (0.04f + 0.16f * random.nextFloat()), paint)
        }
    }

    private fun dots(canvas: Canvas, paint: Paint, s: Float, hue: Float, random: Random) {
        val step = s / 9
        for (x in 1..8) {
            for (y in 1..8) {
                paint.color = colour(hue + x * 8 + y * 8, 0.45f, 1f, 70 + random.nextInt(170))
                canvas.drawCircle(x * step, y * step, step * (0.12f + 0.3f * random.nextFloat()), paint)
            }
        }
    }

    private fun colour(hue: Float, saturation: Float, value: Float, alpha: Int = 255): Int =
        Color.HSVToColor(alpha, floatArrayOf(((hue % 360f) + 360f) % 360f, saturation, value))

    private companion object {
        const val SEED = 6_151L
        const val MOTIFS = 5
    }
}
