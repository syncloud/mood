package org.syncloud.mood.engine.random

fun interface RandomBytes {
    fun next(count: Int): ByteArray
}
