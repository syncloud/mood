package org.syncloud.mood.player

object SwipeDecision {

    const val DISTANCE_FRACTION = 0.28f
    const val FLING_DISTANCE_FRACTION = 0.08f
    const val FLING_VELOCITY = 1000f
    const val MAX_LEFT_FRACTION = 0.6f
    const val MAX_RIGHT_FRACTION = 0.08f
    const val RIGHT_RESISTANCE = 0.25f

    fun follow(offset: Float, delta: Float, width: Float): Float {
        val next = offset + if (offset + delta > 0f) delta * RIGHT_RESISTANCE else delta
        return next.coerceIn(-width * MAX_LEFT_FRACTION, width * MAX_RIGHT_FRACTION)
    }

    fun dislikes(offset: Float, velocity: Float, width: Float): Boolean {
        if (width <= 0f || offset >= 0f) return false
        if (offset <= -width * DISTANCE_FRACTION) return true
        return velocity <= -FLING_VELOCITY && offset <= -width * FLING_DISTANCE_FRACTION
    }
}
