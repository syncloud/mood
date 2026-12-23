package org.syncloud.mood.circle

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

class Fisheye(private val sigma: Float = DEFAULT_SIGMA, val maxStrength: Float = DEFAULT_MAX_STRENGTH) {

    private val mean: Float = (sigma * sqrt(2.0 * PI) * erf(PI / (sigma * sqrt(2.0))) / (2.0 * PI)).toFloat()

    fun warp(angle: Float, finger: Float, strength: Float): Float {
        val delta = wrap(angle - finger)
        return finger + delta + strength * shift(delta)
    }

    fun gain(angle: Float, finger: Float, strength: Float): Float {
        val delta = wrap(angle - finger)
        return 1f + strength * (exp(-delta * delta / (2f * sigma * sigma)) - mean)
    }

    fun strength(rho: Float, centreFraction: Float): Float {
        val inner = smooth(centreFraction + INNER_EASE, RISE_END, rho)
        val outer = 1f - smooth(FADE_START, FADE_END, rho)
        return maxStrength * inner * outer
    }

    private fun shift(delta: Float): Float =
        (sigma * sqrt(PI / 2.0) * erf(delta / (sigma * sqrt(2.0)))).toFloat() - mean * delta

    private fun smooth(from: Float, to: Float, value: Float): Float {
        val t = ((value - from) / (to - from)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    companion object {
        const val DEFAULT_SIGMA = 0.45f
        const val DEFAULT_MAX_STRENGTH = 0.5f
        private const val INNER_EASE = 0.05f
        private const val RISE_END = 0.8f
        private const val FADE_START = 1.35f
        private const val FADE_END = 1.8f

        fun wrap(angle: Float): Float {
            var a = angle % (2f * PI.toFloat())
            if (a > PI.toFloat()) a -= 2f * PI.toFloat()
            if (a <= -PI.toFloat()) a += 2f * PI.toFloat()
            return a
        }

        private fun erf(x: Double): Double {
            val sign = if (x < 0) -1.0 else 1.0
            val v = abs(x)
            val t = 1.0 / (1.0 + 0.3275911 * v)
            val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-v * v)
            return sign * y
        }
    }
}
