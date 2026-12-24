package org.syncloud.mood.cube

data class MapRect(val left: Float, val top: Float, val width: Float, val height: Float) {

    val right: Float
        get() = left + width
    val bottom: Float
        get() = top + height
    val centreX: Float
        get() = left + width / 2f
    val centreY: Float
        get() = top + height / 2f
}
