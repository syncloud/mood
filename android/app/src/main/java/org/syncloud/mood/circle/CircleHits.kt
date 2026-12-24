package org.syncloud.mood.circle

import kotlin.math.hypot

class CircleHits(val radius: Float) {

    fun at(layout: CircleLayout, x: Float, y: Float, reach: Float = radius): CircleNode? =
        layout.nodes
            .map { it to layout.point(it).let { p -> hypot(p.x - x, p.y - y) } }
            .filter { (node, distance) -> distance <= reach * layout.hitScale[node.index] }
            .minByOrNull { it.second }
            ?.first

    fun pillAt(layout: CircleLayout, x: Float, y: Float): CircleNode? =
        layout.nodes.firstOrNull { layout.pill(it).contains(layout.tilt, x, y) }

    fun crossed(layout: CircleLayout, from: CirclePoint, to: CirclePoint): List<CircleNode> {
        val dx = to.x - from.x
        val dy = to.y - from.y
        val lengthSquared = dx * dx + dy * dy
        return layout.nodes
            .mapNotNull { node ->
                val p = layout.point(node)
                val t = if (lengthSquared == 0f) 0f else (((p.x - from.x) * dx + (p.y - from.y) * dy) / lengthSquared).coerceIn(0f, 1f)
                val closestX = from.x + t * dx
                val closestY = from.y + t * dy
                if (hypot(p.x - closestX, p.y - closestY) <= radius * layout.hitScale[node.index]) node to t else null
            }
            .sortedBy { it.second }
            .map { it.first }
    }
}
