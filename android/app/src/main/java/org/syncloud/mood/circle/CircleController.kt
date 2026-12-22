package org.syncloud.mood.circle

import kotlin.math.hypot

class CircleController(
    initial: CirclePath = CirclePath(),
    private val slop: Float,
    private val holdNanos: Long = CircleHold.DEFAULT_HOLD_NANOS,
) {
    var selection: CirclePath = initial
    var stroke: CircleHold? = null
        private set
    private var before = initial
    private var pressNode: CircleNode? = null
    private var pressZone = CircleZone.RING
    private var downX = 0f
    private var downY = 0f
    private var moved = false

    val shown: CirclePath
        get() = stroke?.path ?: selection

    val holding: Boolean
        get() = stroke?.holding == true

    fun down(node: CircleNode?, zone: CircleZone, x: Float, y: Float) {
        pressNode = node
        pressZone = zone
        downX = x
        downY = y
        moved = false
        stroke = null
    }

    fun move(x: Float, y: Float, crossed: List<CircleNode>, zone: CircleZone, now: Long): List<CircleNode> {
        if (!moved && hypot(x - downX, y - downY) > slop) moved = true
        if (!moved) return emptyList()
        val added = mutableListOf<CircleNode>()
        var active = stroke
        if (active == null) {
            val first = startNode(crossed, zone) ?: return emptyList()
            before = selection
            active = CircleHold(holdNanos).also { it.begin(first, selection) }
            stroke = active
            if (!selection.contains(first)) added += first
        }
        added += active.move(crossed, zone == CircleZone.CENTRE, now)
        return added
    }

    fun tick(now: Long): CirclePath? {
        val active = stroke ?: return null
        if (!active.ready(now)) return null
        selection = active.fire()
        return selection
    }

    fun up(zone: CircleZone): CircleOutcome {
        val active = stroke
        stroke = null
        if (active != null) {
            if (active.lift()) return CircleOutcome(CircleAction.NONE, selection)
            val dropped = active.path
            selection = before
            return CircleOutcome(CircleAction.CANCELLED, dropped)
        }
        if (moved) return CircleOutcome(CircleAction.NONE)
        val node = pressNode
        return when {
            node != null -> {
                selection = selection.toggle(node)
                CircleOutcome(CircleAction.SELECTED, selection)
            }
            pressZone == CircleZone.CENTRE && zone == CircleZone.CENTRE ->
                if (selection.isEmpty) CircleOutcome(CircleAction.NONE) else CircleOutcome(CircleAction.PLAY, selection)
            pressZone == CircleZone.OUTSIDE && zone == CircleZone.OUTSIDE && !selection.isEmpty -> {
                val cleared = selection
                selection = CirclePath()
                CircleOutcome(CircleAction.CLEARED, cleared)
            }
            else -> CircleOutcome(CircleAction.NONE)
        }
    }

    private fun startNode(crossed: List<CircleNode>, zone: CircleZone): CircleNode? =
        pressNode ?: crossed.firstOrNull()?.takeIf { pressZone != CircleZone.CENTRE && zone != CircleZone.CENTRE }
}
