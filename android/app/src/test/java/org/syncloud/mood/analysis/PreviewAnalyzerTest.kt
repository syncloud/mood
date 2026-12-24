package org.syncloud.mood.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.vector.Cosine
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class PreviewAnalyzerTest {

    private val assets = File("src/main/assets")
    private val fixture = Fixtures.load("pipeline.json", PipelineFixture.serializer())
    private val signal = SyntheticSignal(fixture.inputRate, fixture.seed).generate(fixture.samples)
    private val mp3 = byteArrayOf(0x49, 0x44, 0x33)

    @Test
    fun embedReturns1280FloatsOfUnitLength() {
        analyzer().use { analyzer ->
            val vector = analyzer.embed(mp3)

            assertEquals(AnalysisSpec.EMBEDDING_SIZE, vector.size)
            assertEquals(1.0, VectorMath.norm(vector), 1e-5)
            val cosine = Cosine.of(fixture.vector.toFloatArray(), vector)
            assertTrue("cosine $cosine", cosine > 0.99999)
        }
    }

    @Test
    fun headsOfAStoredVectorComeBackAsEightFloatsInContractOrder() {
        analyzer().use { analyzer ->
            val heads = analyzer.heads(fixture.vector.toFloatArray())

            assertEquals(8, heads.size)
            assertEquals(
                listOf("relaxed", "aggressive", "happy", "sad", "danceability", "acoustic", "electronic", "instrumental"),
                fixture.heads.map { it.name },
            )
            fixture.heads.forEachIndexed { index, expected ->
                assertEquals(expected.name, expected.probability, heads[index], 1e-4f)
            }
        }
    }

    @Test
    fun headsScaleTheStoredVectorLikeThePc() {
        analyzer().use { analyzer ->
            val unit = fixture.vector.toFloatArray()
            val longer = FloatArray(fixture.vector.size) { fixture.vector[it] * 7f }

            val expected = analyzer.heads(unit)
            val actual = analyzer.heads(longer)

            for (i in expected.indices) assertEquals(HeadSpecs.ALL[i].name, expected[i], actual[i], 1e-5f)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun headsRefuseAVectorOfTheWrongSize() {
        analyzer().use { it.heads(FloatArray(100)) }
    }

    @Test
    fun concurrentEmbedsShareTheModelsSafely() {
        analyzer().use { analyzer ->
            val pool = Executors.newFixedThreadPool(AnalysisSpec.CONCURRENT_SONGS)
            try {
                val results = pool.invokeAll(List(AnalysisSpec.CONCURRENT_SONGS * 2) { Callable { analyzer.embed(mp3) } })
                results.forEach { result ->
                    val vector = result.get()
                    val cosine = Cosine.of(fixture.vector.toFloatArray(), vector)
                    assertTrue("cosine $cosine", cosine > 0.99999)
                }
            } finally {
                pool.shutdown()
                pool.awaitTermination(1, TimeUnit.MINUTES)
            }
        }
    }

    private fun analyzer(): PreviewAnalyzer {
        val threads = IntraOpThreads.count(Runtime.getRuntime().availableProcessors(), AnalysisSpec.CONCURRENT_SONGS)
        return PreviewAnalyzer(ModelLoader(threads, { path -> File(assets, path).readBytes() }, OrtModelSessions())) { bytes ->
            require(bytes.contentEquals(mp3)) { "unexpected input" }
            DecodedAudio(signal, fixture.inputRate)
        }
    }
}
