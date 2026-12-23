package org.syncloud.mood.ui

import org.syncloud.mood.engine.recommend.Activity

data class NoSongsCase(
    val name: String,
    val activity: Activity,
    val firstRunDone: Boolean,
    val cube: Boolean,
    val expected: String,
)
