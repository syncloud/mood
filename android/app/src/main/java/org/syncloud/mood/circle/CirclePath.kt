package org.syncloud.mood.circle

import org.syncloud.mood.engine.cube.Axis

data class CirclePath(val nodes: List<CircleNode> = emptyList()) {

    val isEmpty: Boolean
        get() = nodes.isEmpty()

    val status: String
        get() = nodes.joinToString(" · ") { it.label }

    fun contains(node: CircleNode): Boolean = nodes.any { it.index == node.index }

    fun blocked(node: CircleNode): Boolean = !contains(node) && nodes.any { it.key == node.key }

    fun add(node: CircleNode): CirclePath = if (contains(node) || blocked(node)) this else CirclePath(nodes + node)

    fun remove(node: CircleNode): CirclePath = CirclePath(nodes.filter { it.index != node.index })

    fun toggle(node: CircleNode): CirclePath = when {
        contains(node) -> remove(node)
        blocked(node) -> CirclePath(nodes.map { if (it.key == node.key) node else it })
        else -> CirclePath(nodes + node)
    }

    fun axes(): List<Axis> = nodes.map { Axis(it.key, if (it.high) 1.0 else 0.0) }
}
