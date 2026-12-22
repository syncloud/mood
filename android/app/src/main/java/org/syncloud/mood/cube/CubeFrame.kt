package org.syncloud.mood.cube

data class CubeFrame(
    val layout: CubeLayout,
    val axis: DragAxis,
    val angle: Float,
    val surfaces: List<FaceSurface>,
    val textPx: Float,
    val dpPx: Float,
    val choice: FaceChoice?,
    val ripple: FaceRipple?,
    val loading: Boolean,
)
