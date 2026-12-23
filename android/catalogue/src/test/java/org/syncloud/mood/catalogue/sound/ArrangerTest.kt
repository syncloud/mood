package org.syncloud.mood.catalogue.sound

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.catalogue.Catalogue
import org.syncloud.mood.catalogue.Style
import kotlin.math.abs
import kotlin.math.sqrt

class ArrangerTest {

    private val arranger = Arranger(SAMPLE_RATE)

    @Test
    fun everyStyleIsAudibleAndNeverClips() {
        for (style in Style.entries) {
            val song = Catalogue.songs.first { it.style == style }
            val samples = arranger.render(song, SECONDS)

            assertEquals(style.name, SECONDS * SAMPLE_RATE, samples.size)
            assertTrue("${style.name} peaks at ${peak(samples)}", peak(samples) in 0.05..0.97)
            assertTrue("${style.name} rms is ${rms(samples)}", rms(samples) > 0.01)
        }
    }

    @Test
    fun aSongSoundsTheSameEveryTime() {
        val song = Catalogue.songs.first { it.style == Style.FOLK && it.vocal }

        assertArrayEquals(arranger.render(song, SECONDS), arranger.render(song, SECONDS), 0f)
    }

    @Test
    fun songsOfOneStyleStillDiffer() {
        val (first, second) = Catalogue.songs.filter { it.style == Style.TECHNO }

        assertFalse(arranger.render(first, SECONDS).contentEquals(arranger.render(second, SECONDS)))
    }

    @Test
    fun loudStylesAreLouderThanQuietOnes() {
        val rock = rms(arranger.render(Catalogue.songs.first { it.style == Style.ROCK }, SECONDS))
        val ambient = rms(arranger.render(Catalogue.songs.first { it.style == Style.AMBIENT }, SECONDS))

        assertTrue("rock $rock, ambient $ambient", rock > ambient * 3)
    }

    private fun peak(samples: FloatArray): Double = samples.maxOf { abs(it.toDouble()) }

    private fun rms(samples: FloatArray): Double = sqrt(samples.sumOf { it.toDouble() * it } / samples.size)

    private companion object {
        const val SAMPLE_RATE = 22_050
        const val SECONDS = 6
    }
}
