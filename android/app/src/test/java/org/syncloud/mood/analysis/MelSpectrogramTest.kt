package org.syncloud.mood.analysis

import org.junit.Assert.assertEquals
import org.junit.Test

class MelSpectrogramTest {

    @Test
    fun matchesEssentiaTensorflowInputMusiCNN() {
        val fixture = Fixtures.load("musicnn_mel.json", MelFixture.serializer())
        val signal = SyntheticSignal(fixture.rate, fixture.seed).generate(fixture.samples)
        val mel = MelSpectrogram()

        val values = mel.compute(signal)

        assertEquals(fixture.frames, mel.frameCount(fixture.samples))
        assertEquals(fixture.values.size, values.size)
        fixture.values.forEachIndexed { i, expected ->
            assertEquals("frame ${i / fixture.bands} band ${i % fixture.bands}", expected, values[i], 1e-4f)
        }
    }

    @Test
    fun framesAreCentredOnMultiplesOfTheHop() {
        listOf(
            FrameCountCase(samples = 1, frames = 2),
            FrameCountCase(samples = 256, frames = 2),
            FrameCountCase(samples = 257, frames = 3),
            FrameCountCase(samples = 512, frames = 3),
            FrameCountCase(samples = 8000, frames = 33),
            FrameCountCase(samples = 479818, frames = 1876),
        ).forEach { case ->
            assertEquals("${case.samples} samples", case.frames, MelSpectrogram().frameCount(case.samples))
        }
    }

    @Test
    fun computesOnlyTheRequestedFrames() {
        val signal = SyntheticSignal(16000, 5).generate(8000)
        val all = MelSpectrogram().compute(signal)
        val first = MelSpectrogram().compute(signal, 10)

        assertEquals(10 * AnalysisSpec.BANDS, first.size)
        first.forEachIndexed { i, value -> assertEquals("value $i", all[i], value, 0f) }
    }
}
