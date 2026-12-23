package org.syncloud.mood.analysis

import ai.onnxruntime.OrtSession

class ModelLoader(
    private val effnetThreads: Int,
    private val read: (String) -> ByteArray,
    private val sessions: ModelSessions,
) {

    fun pipeline(): EmbeddingPipeline {
        val environment = sessions.environment()
        val opened = mutableListOf<OrtSession>()
        try {
            val effnet = EffnetModel(environment, open(HeadSpecs.EFFNET_FILE, effnetThreads, opened))
            val heads = HeadSpecs.ALL.map { spec ->
                val metadata = HeadMetadata.parse(read(path(spec.file, "json")).decodeToString())
                val positive = spec.positiveIndex(metadata)
                HeadModel(environment, open(spec.file, 1, opened), spec.name, positive)
            }
            return EmbeddingPipeline(effnet, heads)
        } catch (e: Throwable) {
            for (session in opened) {
                try {
                    session.close()
                } catch (close: Exception) {
                    e.addSuppressed(close)
                }
            }
            throw e
        }
    }

    private fun open(file: String, threads: Int, opened: MutableList<OrtSession>): OrtSession =
        sessions.open(read(path(file, "onnx")), threads).also { opened += it }

    private fun path(file: String, extension: String): String = "$DIRECTORY/$file.$extension"

    companion object {
        const val DIRECTORY = "models"
    }
}
