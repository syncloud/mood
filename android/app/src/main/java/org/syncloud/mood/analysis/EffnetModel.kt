package org.syncloud.mood.analysis

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.syncloud.mood.analysis.AnalysisSpec.BANDS
import org.syncloud.mood.analysis.AnalysisSpec.EFFNET_INPUT
import org.syncloud.mood.analysis.AnalysisSpec.EFFNET_OUTPUT
import org.syncloud.mood.analysis.AnalysisSpec.EMBEDDING_SIZE
import org.syncloud.mood.analysis.AnalysisSpec.PATCH_FRAMES
import java.nio.FloatBuffer

class EffnetModel(private val environment: OrtEnvironment, private val session: OrtSession) : AutoCloseable {

    fun embed(patches: FloatArray, count: Int): FloatArray {
        val shape = longArrayOf(count.toLong(), PATCH_FRAMES.toLong(), BANDS.toLong())
        OnnxTensor.createTensor(environment, FloatBuffer.wrap(patches), shape).use { input ->
            session.run(mapOf(EFFNET_INPUT to input), setOf(EFFNET_OUTPUT)).use { result ->
                val output = result.get(EFFNET_OUTPUT).orElseThrow { IllegalStateException("model returned no $EFFNET_OUTPUT") } as OnnxTensor
                val buffer = output.floatBuffer
                val values = FloatArray(buffer.remaining())
                buffer.get(values)
                require(values.size == count * EMBEDDING_SIZE) { "unexpected embedding size ${values.size}" }
                return values
            }
        }
    }

    override fun close() {
        session.close()
    }
}
