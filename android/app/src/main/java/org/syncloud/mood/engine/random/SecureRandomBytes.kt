package org.syncloud.mood.engine.random

import java.security.SecureRandom

class SecureRandomBytes(private val random: SecureRandom) : RandomBytes {

    override fun next(count: Int): ByteArray = ByteArray(count).also { random.nextBytes(it) }
}
