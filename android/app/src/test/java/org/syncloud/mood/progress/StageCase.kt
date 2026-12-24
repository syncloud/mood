package org.syncloud.mood.progress

import org.syncloud.mood.engine.recommend.Activity

data class StageCase(
    val name: String,
    val activity: Activity,
    val title: String?,
    val count: String,
    val fraction: Float?,
)
