package org.syncloud.mood.player

class ConnectionTracker(private val clock: () -> Long) {

    var status = ConnectionStatus()
        private set

    private var failures = 0
    private var sinceMs: Long? = null
    private var lastMessage = ""
    private var lastProblem: ConnectionProblem? = null
    private var asked = false

    val retryDelayMs: Long
        get() = BACKOFF_MS[failures.coerceAtMost(BACKOFF_MS.lastIndex)]

    fun connecting(byUser: Boolean) {
        if (byUser) reset()
        begin()
        if (!asked) status = ConnectionStatus(ConnectionState.CONNECTING)
    }

    fun connected() {
        reset()
        status = ConnectionStatus(ConnectionState.CONNECTED)
    }

    fun dropped(message: String) {
        begin()
        failures = 0
        lastMessage = message
        lastProblem = ConnectionProblem.LOST
        if (!asked) status = ConnectionStatus(ConnectionState.FAILED, message, problem = ConnectionProblem.LOST)
    }

    fun failed(problem: ConnectionProblem, message: String, byUser: Boolean) {
        begin()
        failures++
        lastMessage = message
        lastProblem = problem
        asked = asked || byUser || problem.needsUser || outOfPatience()
        status = ConnectionStatus(problem.state, message, asked, problem)
    }

    fun hurry() {
        failures = 0
    }

    fun patienceLeftMs(): Long? = if (asked) null else sinceMs?.let { (it + PATIENCE_MS - clock()).coerceAtLeast(0L) }

    fun patienceOver() {
        if (asked || status.state == ConnectionState.CONNECTED || !outOfPatience()) return
        asked = true
        status = ConnectionStatus(
            ConnectionState.FAILED,
            lastMessage.ifBlank { LOST_MESSAGE },
            needsUser = true,
            problem = lastProblem ?: ConnectionProblem.LOST,
        )
    }

    fun disconnected() {
        reset()
        status = ConnectionStatus()
    }

    private fun begin() {
        if (sinceMs == null) sinceMs = clock()
    }

    private fun reset() {
        failures = 0
        sinceMs = null
        lastMessage = ""
        lastProblem = null
        asked = false
    }

    private fun outOfPatience(): Boolean = sinceMs?.let { clock() - it >= PATIENCE_MS } ?: false

    companion object {
        const val PATIENCE_MS = 60_000L
        const val LOST_MESSAGE = "the connection to the Spotify app was lost"
        private val BACKOFF_MS = longArrayOf(0L, 1_000L, 2_000L, 5_000L, 10_000L, 30_000L, 60_000L)
    }
}
