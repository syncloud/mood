package org.syncloud.mood.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.vector.Cosine
import java.io.File

class EmbeddingPipelineTest {

    private val assets = File("src/main/assets")

    @Test
    fun matchesEssentiaOnASyntheticSignal() {
        val effnet = File(assets, "${ModelLoader.DIRECTORY}/${HeadSpecs.EFFNET_FILE}.onnx")
        assertTrue("models missing, build.sh downloads them: $effnet", effnet.exists())
        val fixture = Fixtures.load("pipeline.json", PipelineFixture.serializer())
        val signal = SyntheticSignal(fixture.inputRate, fixture.seed).generate(fixture.samples)

        ModelLoader(2, { path -> File(assets, path).readBytes() }, OrtModelSessions()).pipeline().use { pipeline ->
            val vector = pipeline.embed(signal, fixture.inputRate)
            val heads = pipeline.heads(vector)

            val resampled = LinearResampler(fixture.inputRate, AnalysisSpec.SAMPLE_RATE).resample(signal)
            assertEquals(fixture.patches, Patches.count(resampled.size))
            val cosine = Cosine.of(fixture.vector.toFloatArray(), vector)
            assertTrue("cosine $cosine", cosine > 0.99999)
            assertEquals(fixture.heads.map { it.name }, HeadSpecs.ALL.map { it.name })
            fixture.heads.forEachIndexed { index, expected ->
                assertEquals(expected.name, expected.probability, heads[index], 1e-4f)
            }
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesAudioShorterThanThreeSeconds() {
        ModelLoader(1, { path -> File(assets, path).readBytes() }, OrtModelSessions()).pipeline().use { it.embed(FloatArray(44100 * 2), 44100) }
    }
}
