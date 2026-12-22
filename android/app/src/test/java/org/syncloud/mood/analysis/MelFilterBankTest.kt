package org.syncloud.mood.analysis

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max

class MelFilterBankTest {

    @Test
    fun matchesEssentiaSlaneyUnitTriangleBank() {
        val fixture = Fixtures.load("mel_filters.json", MelFilterFixture.serializer())
        val expected = Array(fixture.bands) { FloatArray(fixture.bins) }
        fixture.entries.forEach { expected[it.band][it.bin] = it.weight }
        val bank = MelFilterBank(fixture.bands, (fixture.bins - 1) * 2, 16000f)

        for (band in 0 until fixture.bands) {
            val actual = FloatArray(fixture.bins)
            bank.weights[band].forEachIndexed { k, w -> actual[bank.starts[band] + k] = w }
            for (bin in 0 until fixture.bins) {
                val want = expected[band][bin]
                assertEquals("band $band bin $bin", want, actual[bin], 1e-5f * max(abs(want), 1e-3f))
            }
        }
    }

    @Test
    fun appliesWeightsToThePowerSpectrum() {
        val bank = MelFilterBank(96, 512, 16000f)
        val magnitude = FloatArray(257) { 2f }
        val bands = FloatArray(96)

        bank.apply(magnitude, bands)

        for (band in 0 until 96) {
            assertEquals("band $band", 4f * bank.weights[band].sum(), bands[band], 1e-5f)
        }
    }
}
