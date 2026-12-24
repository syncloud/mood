package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class ReleaseYearCase(
    val date: String = "",
    val year: Int = 0,
)
