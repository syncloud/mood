package org.syncloud.mood.engine.random

class CountingBytes : RandomBytes {

    private var next = 0

    override fun next(count: Int): ByteArray = ByteArray(count) { (next++).toByte() }
}
