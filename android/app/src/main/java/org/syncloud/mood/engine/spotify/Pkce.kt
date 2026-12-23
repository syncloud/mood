package org.syncloud.mood.engine.spotify

import org.syncloud.mood.engine.random.RandomBytes
import java.security.MessageDigest
import java.util.Base64

class Pkce(private val random: RandomBytes) {

    private val encoder = Base64.getUrlEncoder().withoutPadding()

    fun newVerifier(): String = encoder.encodeToString(random.next(64))

    fun challenge(verifier: String): String =
        encoder.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.encodeToByteArray()))
}
