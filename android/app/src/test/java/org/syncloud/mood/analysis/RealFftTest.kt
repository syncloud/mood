package org.syncloud.mood.analysis

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

class RealFftTest {

    @Test
    fun matchesEssentiaSpectrumOfAWindowedFrame() {
        val fixture = Fixtures.load("spectrum.json", SpectrumFixture.serializer())
        val window = HannWindow(fixture.samples).values
        val signal = SyntheticSignal(fixture.rate, fixture.seed).generate(fixture.samples)
        val frame = FloatArray(fixture.samples) { signal[it] * window[it] }
        val magnitude = FloatArray(fixture.samples / 2 + 1)

        RealFft(fixture.samples).magnitude(frame, magnitude)

        assertEquals(fixture.magnitude.size, magnitude.size)
        fixture.magnitude.forEachIndexed { k, expected ->
            assertEquals("bin $k", expected, magnitude[k], 1e-4f * max(1f, abs(expected)))
        }
    }

    @Test
    fun sineLandsInItsBin() {
        val frame = FloatArray(512) { sin(2.0 * PI * 16 * it / 512).toFloat() }
        val magnitude = FloatArray(257)

        RealFft(512).magnitude(frame, magnitude)

        assertEquals(256f, magnitude[16], 1e-3f)
        magnitude.forEachIndexed { k, value -> if (k != 16) assertEquals("bin $k", 0f, value, 1e-3f) }
    }
}
