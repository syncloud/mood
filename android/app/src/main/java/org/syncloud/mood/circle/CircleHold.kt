package org.syncloud.mood.circle

class CircleHold(private val holdNanos: Long = DEFAULT_HOLD_NANOS) {

    var path: CirclePath = CirclePath()
        private set
    var fired: Boolean = false
        private set
    private var centreSince: Long? = null

    val holding: Boolean
        get() = centreSince != null && !fired

    fun begin(first: CircleNode, existing: CirclePath = CirclePath()) {
        path = if (existing.contains(first)) existing else CirclePath().add(first)
        fired = false
        centreSince = null
    }

    fun move(crossed: List<CircleNode>, inCentre: Boolean, now: Long): List<CircleNode> {
        if (fired) return emptyList()
        if (inCentre) {
            if (centreSince == null && !path.isEmpty) centreSince = now
            return emptyList()
        }
        centreSince = null
        val added = mutableListOf<CircleNode>()
        crossed.forEach { node ->
            val next = path.add(node)
            if (next != path) {
                path = next
                added += node
            }
        }
        return added
    }

    fun progress(now: Long): Float {
        val since = centreSince ?: return if (fired) 1f else 0f
        return ((now - since).toFloat() / holdNanos).coerceIn(0f, 1f)
    }

    fun ready(now: Long): Boolean = !fired && !path.isEmpty && centreSince?.let { now - it >= holdNanos } == true

    fun fire(): CirclePath {
        fired = true
        return path
    }

    fun lift(): Boolean {
        centreSince = null
        return fired
    }

    companion object {
        const val DEFAULT_HOLD_NANOS = 2_000_000_000L
    }
}
