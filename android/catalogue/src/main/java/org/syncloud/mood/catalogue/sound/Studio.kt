package org.syncloud.mood.catalogue.sound

import org.syncloud.mood.catalogue.Song
import java.util.Random
import kotlin.math.roundToInt

class Studio(val sampleRate: Int, val song: Song, seconds: Int) {

    val length = seconds * sampleRate
    val random = Random(song.number * SEED_PRIME + song.tempo)
    val harmony = Harmony(song.root, song.minor, random)
    val mix = Mix(length)
    val pluck = Pluck(sampleRate, random)
    val keys = Keys(sampleRate)
    val saw = Saw(sampleRate)
    val voice = Voice(sampleRate, random)
    val drums = Drums(sampleRate, random)
    val beat = sampleRate * 60.0 / song.tempo
    val bars = (length / (beat * 4)).toInt() + 1

    fun at(position: Double): Int = (position * beat).roundToInt()

    fun span(beats: Double): Int = (beats * beat).roundToInt()

    fun velocity(base: Double): Double = base * (0.85 + 0.3 * random.nextDouble())

    fun chance(odds: Double): Boolean = random.nextDouble() < odds

    private companion object {
        const val SEED_PRIME = 1_000_003L
    }
}
