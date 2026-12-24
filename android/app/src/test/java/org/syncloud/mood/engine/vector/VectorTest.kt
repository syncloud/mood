package org.syncloud.mood.engine.vector

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.syncloud.mood.engine.random.Pcg

class VectorTest {

    @Test
    fun codecWritesLittleEndianFloat32() {
        listOf(
            CodecCase("one", floatArrayOf(1f), bytes(0x00, 0x00, 0x80, 0x3F)),
            CodecCase("negative", floatArrayOf(-2.5f), bytes(0x00, 0x00, 0x20, 0xC0)),
            CodecCase("values keep their order", floatArrayOf(0.5f, 2f), bytes(0x00, 0x00, 0x00, 0x3F, 0x00, 0x00, 0x00, 0x40)),
            CodecCase("empty", floatArrayOf(), bytes()),
        ).forEach { case ->
            assertArrayEquals(case.name, case.bytes, VectorCodec.encode(case.values))
            assertArrayEquals(case.name, case.values, VectorCodec.decode(case.bytes), 0f)
        }
    }

    @Test
    fun codecRoundTrip() {
        val values = floatArrayOf(0.5f, -1.25f, 3e-7f, 0f)

        assertArrayEquals(values, VectorCodec.decode(VectorCodec.encode(values)), 0f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun decodeRejectsBadLength() {
        VectorCodec.decode(byteArrayOf(1, 2, 3))
    }

    @Test
    fun cosine() {
        assertEquals(1.0, Cosine.of(floatArrayOf(1f, 0f), floatArrayOf(1f, 0f)), 1e-9)
        assertEquals(0.0, Cosine.of(floatArrayOf(1f, 0f), floatArrayOf(0f, 1f)), 1e-9)
        assertEquals(0.0, Cosine.of(floatArrayOf(1f, 0f), floatArrayOf(1f, 0f, 0f)), 0.0)
        assertEquals(0.0, Cosine.max(floatArrayOf(1f, 0f), emptyList()), 0.0)
    }

    @Test
    fun kMeansSeparatesClusters() {
        val points = mutableListOf<FloatArray>()
        for (i in 0 until 20) {
            val jitter = (i % 5) * 0.01f
            points += floatArrayOf(1f, jitter, 0f)
            points += floatArrayOf(0f, jitter, 1f)
        }

        val centroids = KMeans.run(points, 2, 20, Pcg(1uL, 2uL))

        assertEquals(2, centroids.size)
        assertTrue(Cosine.max(floatArrayOf(1f, 0f, 0f), centroids) >= 0.99)
        assertTrue(Cosine.max(floatArrayOf(0f, 0f, 1f), centroids) >= 0.99)
    }

    @Test
    fun kMeansCapsK() {
        assertEquals(1, KMeans.run(listOf(floatArrayOf(1f, 0f)), 5, 10, Pcg(3uL, 4uL)).size)
    }

    @Test
    fun clusterCount() {
        listOf(ClusterCountCase(0, 1), ClusterCountCase(1, 1), ClusterCountCase(8, 2), ClusterCountCase(50, 5), ClusterCountCase(10000, 8)).forEach { case ->
            assertEquals("n=${case.n}", case.k, KMeans.clusterCount(case.n))
        }
    }

    @Test
    fun normalizeAndMean() {
        assertArrayEquals(floatArrayOf(0.6f, 0.8f), VectorOps.normalize(floatArrayOf(3f, 4f)), 1e-7f)
        assertArrayEquals(floatArrayOf(0f, 0f), VectorOps.normalize(floatArrayOf(0f, 0f)), 0f)
        assertArrayEquals(floatArrayOf(2f, 3f), VectorOps.mean(listOf(floatArrayOf(1f, 2f), floatArrayOf(3f, 4f))), 0f)
    }

    private fun bytes(vararg values: Int): ByteArray = ByteArray(values.size) { values[it].toByte() }
}
