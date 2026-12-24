package org.syncloud.mood.analysis

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class LinearResamplerTest {

    @Test
    fun matchesEssentiaStreamingResample() {
        val fixture = Fixtures.load("resample.json", ResampleFixture.serializer())
        fixture.cases.forEach { case ->
            val input = SyntheticSignal(case.inputRate, case.seed).generate(case.samples)
            val output = LinearResampler(case.inputRate, case.outputRate).resample(input)
            assertEquals("length from ${case.inputRate} Hz", case.output.size, output.size)
            case.output.forEachIndexed { i, expected ->
                assertEquals("${case.inputRate} Hz sample $i", expected, output[i], 1e-6f)
            }
        }
    }

    @Test
    fun repeatsTheFirstSampleThenLagsOneInputSample() {
        val ramp = FloatArray(100) { it.toFloat() }
        val output = LinearResampler(44100, 16000).resample(ramp)
        val step = 1.0 / (16000f / 44100f).toDouble()

        assertEquals(37, output.size)
        assertEquals(0f, output[0], 0f)
        for (k in 1 until output.size) {
            assertEquals("sample $k", (k * step - 1.0).toFloat(), output[k], 1e-4f)
        }
    }

    @Test
    fun sameRateIsACopy() {
        val input = floatArrayOf(0.1f, -0.2f, 0.3f)
        assertArrayEquals(input, LinearResampler(16000, 16000).resample(input), 0f)
    }

    @Test
    fun singleSampleGivesNothing() {
        assertEquals(0, LinearResampler(44100, 16000).resample(floatArrayOf(1f)).size)
    }
}
