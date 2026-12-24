package org.syncloud.mood.engine.mood

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.syncloud.mood.engine.AuthStates
import org.syncloud.mood.engine.random.CountingBytes
import java.time.Duration
import java.time.Instant

class AuthStatesTest {

    private var now = Instant.parse("2026-12-17T12:00:00Z")

    @Test
    fun statesAreSingleUseAndExpire() {
        val states = AuthStates(Duration.ofMinutes(10), { now }, CountingBytes())
        val state = states.issue("")
        assertEquals("000102030405060708090a0b0c0d0e0f", state)
        assertNotNull("fresh state rejected", states.consume(state))
        assertNull("state reused", states.consume(state))

        val old = states.issue("")
        now = now.plus(Duration.ofMinutes(11))
        assertNull("expired state accepted", states.consume(old))
        assertNull("unknown state accepted", states.consume("forged"))
    }

    @Test
    fun statesKeepTheVerifierUntilCleared() {
        val states = AuthStates(Duration.ofMinutes(10), { now }, CountingBytes())
        val state = states.issue("verifier-1")
        assertEquals("verifier-1", states.consume(state))

        val pending = states.issue("verifier-2")
        states.clear()
        assertNull("cleared state accepted", states.consume(pending))
    }
}
