package org.syncloud.mood.catalogue.sound

import java.util.Random
import kotlin.math.pow

class Harmony(private val root: Int, minor: Boolean, random: Random) {

    private val scale = if (minor) MINOR else MAJOR
    private val progression = (if (minor) MINOR_PROGRESSIONS else MAJOR_PROGRESSIONS).let { it[random.nextInt(it.size)] }

    fun degree(bar: Int): Int = progression[bar % progression.size]

    fun chord(bar: Int, octave: Int, sevenths: Boolean = false): IntArray {
        val degree = degree(bar)
        val steps = if (sevenths) intArrayOf(0, 2, 4, 6) else intArrayOf(0, 2, 4)
        return IntArray(steps.size) { note(degree + steps[it], octave) }
    }

    fun bass(bar: Int, octave: Int): Int = note(degree(bar), octave)

    fun note(step: Int, octave: Int): Int {
        val wrapped = Math.floorMod(step, scale.size)
        val shift = Math.floorDiv(step, scale.size)
        return root + scale[wrapped] + 12 * (octave + shift)
    }

    fun melody(bar: Int, octave: Int, previous: Int, random: Random): Int {
        val chord = chord(bar, octave)
        val target = chord[random.nextInt(chord.size)]
        return if (previous == 0 || random.nextInt(3) == 0) target else nearestStep(previous, random.nextInt(5) - 2, octave)
    }

    private fun nearestStep(previous: Int, move: Int, octave: Int): Int {
        val candidates = (-2 * scale.size..3 * scale.size).map { note(it, octave) }
        val index = candidates.indexOfFirst { it >= previous }.coerceAtLeast(0)
        return candidates[(index + move).coerceIn(0, candidates.lastIndex)]
    }

    companion object {
        private val MAJOR = intArrayOf(0, 2, 4, 5, 7, 9, 11)
        private val MINOR = intArrayOf(0, 2, 3, 5, 7, 8, 10)
        private val MAJOR_PROGRESSIONS = listOf(intArrayOf(0, 4, 5, 3), intArrayOf(0, 3, 4, 0), intArrayOf(5, 3, 0, 4), intArrayOf(0, 5, 3, 4))
        private val MINOR_PROGRESSIONS = listOf(intArrayOf(0, 5, 2, 6), intArrayOf(0, 3, 4, 0), intArrayOf(0, 6, 5, 4), intArrayOf(0, 3, 6, 2))

        fun frequency(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)
    }
}
