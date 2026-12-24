package org.syncloud.mood.cube

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sign

class CubeGesture(
    private val dragSpanPx: Float,
    private val lockSlopPx: Float = DEFAULT_LOCK_SLOP_PX,
) {

    var axis: DragAxis = DragAxis.NONE
        private set
    var angle: Float = 0f
        private set
    private var pendingX = 0f
    private var pendingY = 0f
    private var travel = 0f

    fun start() {
        axis = DragAxis.NONE
        angle = 0f
        pendingX = 0f
        pendingY = 0f
        travel = 0f
    }

    fun drag(dx: Float, dy: Float) {
        when (axis) {
            DragAxis.NONE -> {
                pendingX += dx
                pendingY += dy
                if (hypot(pendingX, pendingY) < lockSlopPx) return
                if (abs(pendingX) >= abs(pendingY)) {
                    axis = DragAxis.HORIZONTAL
                    travel = pendingX
                } else {
                    axis = DragAxis.VERTICAL
                    travel = pendingY
                }
            }
            DragAxis.HORIZONTAL -> travel += dx
            DragAxis.VERTICAL -> travel += dy
        }
        angle = (travel / dragSpanPx * QUARTER_TURN).coerceIn(-QUARTER_TURN, QUARTER_TURN)
    }

    fun release(velocityX: Float, velocityY: Float): Int {
        val velocity = when (axis) {
            DragAxis.HORIZONTAL -> velocityX
            DragAxis.VERTICAL -> velocityY
            DragAxis.NONE -> return 0
        }
        val angular = velocity / dragSpanPx * QUARTER_TURN
        val direction = sign(angular).toInt()
        return when {
            abs(angular) >= FLING_RADIANS_PER_SECOND ->
                if (angle == 0f || sign(angle).toInt() == direction) direction else 0
            abs(angle) > SNAP_ANGLE -> sign(angle).toInt()
            else -> 0
        }
    }

    companion object {
        const val QUARTER_TURN = (PI / 2).toFloat()
        const val SNAP_ANGLE = (PI / 6).toFloat()
        const val FLING_RADIANS_PER_SECOND = 2.5f
        const val DEFAULT_LOCK_SLOP_PX = 12f
    }
}
