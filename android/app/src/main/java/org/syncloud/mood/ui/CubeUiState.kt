package org.syncloud.mood.ui

import org.syncloud.mood.engine.cube.Dimension
import org.syncloud.mood.circle.CirclePath
import org.syncloud.mood.cube.DefaultDimensions
import org.syncloud.mood.cube.FaceChoice

data class CubeUiState(
    val dimensions: List<Dimension> = DefaultDimensions.ALL,
    val error: String = "",
    val loading: Boolean = false,
    val label: String = "",
    val choice: FaceChoice? = null,
    val circle: CirclePath = CirclePath(),
)
