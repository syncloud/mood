package org.syncloud.mood.analysis

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession

interface ModelSessions {
    fun environment(): OrtEnvironment
    fun open(model: ByteArray, threads: Int): OrtSession
}
