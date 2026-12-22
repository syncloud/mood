package org.syncloud.mood.analysis

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession

class OrtModelSessions : ModelSessions {

    override fun environment(): OrtEnvironment = OrtEnvironment.getEnvironment()

    override fun open(model: ByteArray, threads: Int): OrtSession =
        OrtOptions.create(threads).use { environment().createSession(model, it) }
}
