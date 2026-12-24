package org.syncloud.mood.circle

import org.syncloud.mood.engine.cube.Dimension

object CircleNodes {

    fun of(dimensions: List<Dimension>): List<CircleNode> {
        val high = dimensions.mapIndexed { i, d -> CircleNode(i, d.key, high = true, label = d.high.uppercase()) }
        val low = dimensions.mapIndexed { i, d -> CircleNode(i + dimensions.size, d.key, high = false, label = d.low.uppercase()) }
        return high + low
    }

    fun opposite(nodes: List<CircleNode>, node: CircleNode): CircleNode = nodes[(node.index + nodes.size / 2) % nodes.size]
}
