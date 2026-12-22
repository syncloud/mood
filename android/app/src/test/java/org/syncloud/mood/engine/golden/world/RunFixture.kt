package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class RunFixture(
    val now: String = "",
    val options: RunOptions = RunOptions(),
    val world: RunWorld = RunWorld(),
    val runs: List<RunResult> = emptyList(),
)
