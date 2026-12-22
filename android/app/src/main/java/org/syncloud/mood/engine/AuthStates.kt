package org.syncloud.mood.engine

import org.syncloud.mood.engine.random.RandomBytes
import org.syncloud.mood.engine.time.Instants
import java.time.Duration
import java.time.Instant

class AuthStates(private val ttl: Duration, private val now: () -> Instant, private val random: RandomBytes) {

    private val lock = Any()
    private val issued = HashMap<String, AuthState>()

    fun issue(verifier: String): String {
        val state = random.next(16).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        synchronized(lock) {
            val current = now()
            issued.entries.removeAll { expired(it.value, current) }
            issued[state] = AuthState(current, verifier)
        }
        return state
    }

    fun consume(state: String): String? = synchronized(lock) {
        val found = issued.remove(state) ?: return null
        if (expired(found, now())) null else found.verifier
    }

    fun clear() {
        synchronized(lock) { issued.clear() }
    }

    private fun expired(state: AuthState, current: Instant): Boolean = Instants.saturatedNanos(state.issued, current) > ttl.toNanos()
}
