package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable

@Serializable
data class TextKeyFixture(
    val cases: List<TextKeyCase> = emptyList(),
    val tracks: List<TrackKeyCase> = emptyList(),
    val trim: List<StringCase> = emptyList(),
    val lower: List<StringCase> = emptyList(),
    val upper: List<StringCase> = emptyList(),
)
