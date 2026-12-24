package org.syncloud.mood.catalogue.sound

import java.util.Random
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

class Voice(private val sampleRate: Int, private val random: Random) {

    fun sing(out: FloatArray, start: Int, midi: Int, length: Int, gain: Double, vowel: Vowel, shout: Double, consonant: Boolean) {
        if (start < 0 || start >= out.size) return
        val base = Harmony.frequency(midi)
        val formants = listOf(
            Biquad.bandPass(sampleRate, vowel.first, FIRST_WIDTH),
            Biquad.bandPass(sampleRate, vowel.second, SECOND_WIDTH),
            Biquad.bandPass(sampleRate, vowel.third, THIRD_WIDTH),
        )
        val tilt = Biquad.lowPass(sampleRate, TILT_CUTOFF * (1 + 2 * shout))
        val hiss = Biquad.bandPass(sampleRate, SIBILANT_CENTRE, SIBILANT_WIDTH)
        val rate = VIBRATO_RATE + random.nextDouble()
        val attack = sampleRate * ATTACK_SECONDS
        val release = min(sampleRate * RELEASE_SECONDS, length / 2.0)
        val scoop = sampleRate * SCOOP_SECONDS
        val hissLength = if (consonant) (sampleRate * SIBILANT_SECONDS).toInt() else 0
        var phase = 0.0
        var drift = 0.0
        for (n in 0 until minOf(length, out.size - start)) {
            val t = n.toDouble() / sampleRate
            drift = 0.999 * drift + 0.001 * (random.nextDouble() * 2 - 1)
            val depth = VIBRATO_CENTS * min(1.0, t / VIBRATO_ONSET)
            val bend = if (n < scoop) -SCOOP_CENTS * (1 - n / scoop) else 0.0
            val cents = depth * sin(2 * PI * rate * t) + bend + drift * JITTER_CENTS
            phase += base * 2.0.pow(cents / 1200) / sampleRate
            if (phase >= 1.0) phase -= 1.0
            val breath = (random.nextDouble() * 2 - 1) * (BREATH + 0.1 * shout)
            val source = tilt.process(2 * phase - 1 + breath)
            var v = formants[0].process(source) + SECOND_GAIN * formants[1].process(source) + THIRD_GAIN * formants[2].process(source)
            v *= FORMANT_GAIN
            if (shout > 0) v = tanh(v * (1 + 3 * shout))
            val rise = if (n < attack) n / attack else 1.0
            val tail = if (n > length - release) (length - n) / release else 1.0
            var sample = v * rise * tail
            if (n < hissLength) sample += SIBILANT_GAIN * hiss.process(random.nextDouble() * 2 - 1) * (1 - n.toDouble() / hissLength)
            out[start + n] += (sample * gain).toFloat()
        }
    }

    private companion object {
        const val FIRST_WIDTH = 90.0
        const val SECOND_WIDTH = 120.0
        const val THIRD_WIDTH = 180.0
        const val SECOND_GAIN = 0.6
        const val THIRD_GAIN = 0.35
        const val FORMANT_GAIN = 4.0
        const val TILT_CUTOFF = 2_400.0
        const val VIBRATO_RATE = 5.0
        const val VIBRATO_CENTS = 22.0
        const val VIBRATO_ONSET = 0.25
        const val JITTER_CENTS = 60.0
        const val SCOOP_SECONDS = 0.06
        const val SCOOP_CENTS = 40.0
        const val ATTACK_SECONDS = 0.05
        const val RELEASE_SECONDS = 0.09
        const val BREATH = 0.08
        const val SIBILANT_CENTRE = 5_500.0
        const val SIBILANT_WIDTH = 3_000.0
        const val SIBILANT_SECONDS = 0.05
        const val SIBILANT_GAIN = 0.5
    }
}
