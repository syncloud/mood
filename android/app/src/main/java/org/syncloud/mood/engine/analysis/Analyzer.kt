package org.syncloud.mood.engine.analysis

interface Analyzer {
    fun embed(mp3: ByteArray): FloatArray
    fun heads(vector: FloatArray): FloatArray
}
