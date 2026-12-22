package org.syncloud.mood.analysis

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.syncloud.mood.analysis.AnalysisSpec.HEAD_INPUT
import org.syncloud.mood.analysis.AnalysisSpec.HEAD_OUTPUT
import java.nio.FloatBuffer

class HeadModel(
    private val environment: OrtEnvironment,
    private val session: OrtSession,
    val name: String,
    private val positive: Int,
) : AutoCloseable {

    fun probability(input: FloatArray): Float {
        val shape = longArrayOf(1, input.size.toLong())
        OnnxTensor.createTensor(environment, FloatBuffer.wrap(input), shape).use { tensor ->
            session.run(mapOf(HEAD_INPUT to tensor), setOf(HEAD_OUTPUT)).use { result ->
                val output = result.get(HEAD_OUTPUT).orElseThrow { IllegalStateException("$name returned no $HEAD_OUTPUT") } as OnnxTensor
                val buffer = output.floatBuffer
                require(positive < buffer.remaining()) { "$name has no class $positive" }
                return buffer.get(positive)
            }
        }
    }

    override fun close() {
        session.close()
    }
}
