package org.syncloud.mood.cube

data class LabelKey(
    val face: FaceAxes,
    val labels: SideLabelSet,
    val size: Int,
    val textPx: Int,
)
