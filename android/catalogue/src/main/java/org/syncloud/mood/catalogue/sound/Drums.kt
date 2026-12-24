package org.syncloud.mood.catalogue.sound

import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class Drums(private val sampleRate: Int, private val random: Random) {

    fun kick(out: FloatArray, start: Int, gain: Double, decay: Double = 0.22) {
        var phase = 0.0
        hit(out, start, 0.45) { n, t ->
            phase += 2 * PI * (45 + 115 * exp(-t / 0.032)) / sampleRate
            val click = if (n < CLICK_SAMPLES) noise() * 0.4 else 0.0
            (sin(phase) * exp(-t / decay) + click) * gain
        }
    }

    fun snare(out: FloatArray, start: Int, gain: Double, decay: Double = 0.12) {
        val body = Biquad.bandPass(sampleRate, 1_900.0, 2_400.0)
        hit(out, start, 0.3) { _, t ->
            (body.process(noise()) * 1.6 * exp(-t / decay) + 0.45 * sin(2 * PI * 185 * t) * exp(-t / 0.045)) * gain
        }
    }

    fun hat(out: FloatArray, start: Int, gain: Double, open: Boolean) {
        val air = Biquad.highPass(sampleRate, 7_000.0)
        val decay = if (open) 0.16 else 0.028
        hit(out, start, decay * 4) { _, t -> air.process(noise()) * exp(-t / decay) * gain }
    }

    fun clap(out: FloatArray, start: Int, gain: Double) {
        val body = Biquad.bandPass(sampleRate, 1_200.0, 1_400.0)
        hit(out, start, 0.25) { _, t ->
            val bursts = BURSTS.sumOf { at -> if (t >= at) exp(-(t - at) / 0.006) else 0.0 }
            body.process(noise()) * (bursts + 0.5 * exp(-t / 0.07)) * gain
        }
    }

    fun crash(out: FloatArray, start: Int, gain: Double) {
        val air = Biquad.highPass(sampleRate, 4_000.0)
        hit(out, start, 2.0) { _, t -> air.process(noise()) * exp(-t / 0.9) * gain }
    }

    fun ride(out: FloatArray, start: Int, gain: Double) {
        val air = Biquad.highPass(sampleRate, 6_000.0)
        hit(out, start, 1.2) { _, t ->
            val ping = sin(2 * PI * 3_150 * t + 2.5 * sin(2 * PI * 4_440 * t))
            (0.5 * ping * exp(-t / 0.5) + air.process(noise()) * exp(-t / 0.25)) * gain
        }
    }

    fun brush(out: FloatArray, start: Int, gain: Double) {
        val soft = Biquad.bandPass(sampleRate, 3_000.0, 4_000.0)
        hit(out, start, 0.35) { _, t -> soft.process(noise()) * (1 - exp(-t / 0.02)) * exp(-t / 0.09) * gain }
    }

    fun shaker(out: FloatArray, start: Int, gain: Double) {
        val air = Biquad.highPass(sampleRate, 5_000.0)
        hit(out, start, 0.12) { _, t -> air.process(noise()) * (1 - exp(-t / 0.008)) * exp(-t / 0.03) * gain }
    }

    fun crackle(out: FloatArray, gain: Double) {
        val hiss = Biquad.lowPass(sampleRate, 3_500.0)
        for (n in out.indices) {
            val pop = if (random.nextInt(CRACKLE_ODDS) == 0) noise() * 6 else 0.0
            out[n] += ((hiss.process(noise()) * 0.3 + pop) * gain).toFloat()
        }
    }

    private fun hit(out: FloatArray, start: Int, seconds: Double, sample: (Int, Double) -> Double) {
        if (start < 0 || start >= out.size) return
        val length = minOf((seconds * sampleRate).toInt(), out.size - start)
        for (n in 0 until length) {
            out[start + n] += sample(n, n.toDouble() / sampleRate).toFloat()
        }
    }

    private fun noise(): Double = random.nextDouble() * 2 - 1

    private companion object {
        const val CLICK_SAMPLES = 90
        const val CRACKLE_ODDS = 2_500
        val BURSTS = doubleArrayOf(0.0, 0.011, 0.023)
    }
}
