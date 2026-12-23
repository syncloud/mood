package org.syncloud.mood.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SigningFingerprintTest {

    @Test
    fun formatsTheDigestLikeKeytool() {
        val digest = byteArrayOf(0x96.toByte(), 0xC2.toByte(), 0x0A, 0x00, 0xFF.toByte())

        assertEquals("96:C2:0A:00:FF", SigningFingerprint.format(digest))
    }
}
