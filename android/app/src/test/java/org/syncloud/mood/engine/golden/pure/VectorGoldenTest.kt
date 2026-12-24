package org.syncloud.mood.engine.golden.pure

import org.junit.Assert.assertEquals
import org.junit.Test
import org.syncloud.mood.engine.random.Pcg
import org.syncloud.mood.engine.vector.Cosine
import org.syncloud.mood.engine.vector.KMeans
import org.syncloud.mood.engine.vector.VectorCodec
import org.syncloud.mood.engine.vector.VectorOps

class VectorGoldenTest {

    private val fixture = GoldenFixtures.load("vector.json", VectorFixture.serializer())

    @Test
    fun cosineGivesTheSameSimilarity() {
        assertEquals(33, fixture.cosine.size)
        fixture.cosine.forEachIndexed { i, case ->
            assertEquals("cosine $i", case.value, Cosine.of(GoldenAssert.array(case.a), GoldenAssert.array(case.b)), GoldenAssert.TOLERANCE)
        }
    }

    @Test
    fun maxCosineGivesTheSameSimilarity() {
        assertEquals(13, fixture.maxCosine.size)
        fixture.maxCosine.forEachIndexed { i, case ->
            val set = case.set.map { GoldenAssert.array(it) }
            assertEquals("maxCosine $i", case.value, Cosine.max(GoldenAssert.array(case.vector), set), GoldenAssert.TOLERANCE)
        }
    }

    @Test
    fun normalizeAndMeanGiveTheSameVectors() {
        assertEquals(19, fixture.normalize.size)
        assertEquals(8, fixture.mean.size)
        fixture.normalize.forEachIndexed { i, case ->
            GoldenAssert.floats("normalize $i", case.output, VectorOps.normalize(GoldenAssert.array(case.input)))
        }
        fixture.mean.forEachIndexed { i, case ->
            GoldenAssert.floats("mean $i", case.output, VectorOps.mean(case.points.map { GoldenAssert.array(it) }))
        }
    }

    @Test
    fun clusterCountIsTheSame() {
        assertEquals(14, fixture.clusterCount.size)
        fixture.clusterCount.forEach { case -> assertEquals("clusterCount ${case.n}", case.k, KMeans.clusterCount(case.n)) }
    }

    @Test
    fun codecWritesTheSameBytes() {
        assertEquals(8, fixture.codec.size)
        fixture.codec.forEachIndexed { i, case ->
            val values = GoldenAssert.array(case.values)
            val bytes = VectorCodec.encode(values)
            assertEquals("codec $i encode", case.hex, bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) })
            GoldenAssert.floats("codec $i decode", case.values, VectorCodec.decode(bytes))
        }
    }

    @Test
    fun kMeansFindsTheSameCentroids() {
        assertEquals(8, fixture.kmeans.size)
        fixture.kmeans.forEachIndexed { i, case ->
            val rng = Pcg(case.seed1.toULong(), case.seed2.toULong())
            val centroids = KMeans.run(case.points.map { GoldenAssert.array(it) }, case.k, case.iterations, rng)
            GoldenAssert.vectors("kmeans $i seeds ${case.seed1}/${case.seed2} k ${case.k}", case.centroids, centroids)
        }
    }
}
