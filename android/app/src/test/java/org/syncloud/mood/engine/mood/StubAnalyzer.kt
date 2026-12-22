package org.syncloud.mood.engine.mood

import org.syncloud.mood.engine.analysis.Analyzer
import org.syncloud.mood.engine.analysis.Embedder

class StubAnalyzer : Analyzer {

    override fun embed(mp3: ByteArray): FloatArray {
        require(mp3.isNotEmpty()) { "empty mp3" }
        return FloatArray(Embedder.DIMENSIONS).also { it[0] = 1f }
    }

    override fun heads(vector: FloatArray): FloatArray = FloatArray(Embedder.HEAD_COUNT) { (it + 1) / 10f }
}
