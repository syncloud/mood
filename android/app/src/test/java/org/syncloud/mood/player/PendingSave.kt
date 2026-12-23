package org.syncloud.mood.player

class PendingSave(
    val uri: String,
    val adding: Boolean,
    val saved: () -> Unit,
    val failed: (Throwable) -> Unit,
)
