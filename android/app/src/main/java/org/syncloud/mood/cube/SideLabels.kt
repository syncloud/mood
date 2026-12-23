package org.syncloud.mood.cube

import org.syncloud.mood.engine.cube.Dimension

object SideLabels {

    fun of(x: Dimension, y: Dimension): SideLabelSet = SideLabelSet(
        left = x.low,
        right = x.high,
        bottom = y.low,
        top = y.high,
    )
}
