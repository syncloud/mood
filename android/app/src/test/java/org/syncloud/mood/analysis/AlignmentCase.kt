package org.syncloud.mood.analysis

data class AlignmentCase(
    val name: String,
    val decoded: Int,
    val delay: Int?,
    val padding: Int?,
    val expectedSize: Int,
    val leadingZeros: Int,
    val firstSample: Int,
)
