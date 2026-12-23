package org.syncloud.mood.cube

import kotlin.math.min

data class CubeLayout(val centreX: Float, val centreY: Float, val half: Float) {

    val left: Float
        get() = centreX - half
    val right: Float
        get() = centreX + half
    val top: Float
        get() = centreY - half
    val bottom: Float
        get() = centreY + half

    companion object {
        fun fit(width: Float, height: Float, side: Float, top: Float, bottom: Float): CubeLayout {
            val availableWidth = (width - 2f * side).coerceAtLeast(0f)
            val availableHeight = (height - top - bottom).coerceAtLeast(0f)
            return CubeLayout(width / 2f, top + availableHeight / 2f, min(availableWidth, availableHeight) / 2f)
        }
    }
}
