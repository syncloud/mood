package org.syncloud.mood.analysis

fun interface AudioDecoder {
    fun decode(bytes: ByteArray): DecodedAudio
}
