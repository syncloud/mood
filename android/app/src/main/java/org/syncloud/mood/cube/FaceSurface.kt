package org.syncloud.mood.cube

data class FaceSurface(
    val box: BoxFace,
    val face: FaceAxes,
    val hue: Float,
    val labels: SideLabelSet,
)
