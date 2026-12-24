package org.syncloud.mood.analysis

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession

class RecordingSessions(private val delegate: ModelSessions) : ModelSessions {

    val opened = mutableListOf<OrtSession>()

    override fun environment(): OrtEnvironment = delegate.environment()

    override fun open(model: ByteArray, threads: Int): OrtSession = delegate.open(model, threads).also { opened += it }
}
