package org.syncloud.mood.engine.analysis

import java.util.concurrent.CountDownLatch

class FakeAnalyzer(
    private val delayMillis: Long = 0,
    private val fail: Boolean = false,
    private val short: Boolean = false,
    private val gate: CountDownLatch? = null,
) : Analyzer {

    private val lock = Any()
    private var active = 0
    var peak = 0
        private set
    val got = mutableListOf<ByteArray>()

    override fun embed(mp3: ByteArray): FloatArray {
        synchronized(lock) {
            active++
            peak = maxOf(peak, active)
            got += mp3
        }
        try {
            gate?.await()
            Thread.sleep(delayMillis)
        } finally {
            synchronized(lock) { active-- }
        }
        if (fail) throw IllegalStateException("decoder failed")
        if (short) return floatArrayOf(1f)
        val vector = FloatArray(Embedder.DIMENSIONS)
        vector[0] = 0.6f
        vector[Embedder.DIMENSIONS - 1] = 0.8f
        return vector
    }

    override fun heads(vector: FloatArray): FloatArray {
        require(vector.size == Embedder.DIMENSIONS) { "wrong vector size" }
        return floatArrayOf(0.1f, 0.2f, 0.3f, 0.4f, 0.5f, 0.6f, 0.7f, 0.8f)
    }
}
