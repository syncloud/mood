package org.syncloud.mood.player

class PendingConnect(
    val clientId: String,
    val atMs: Long,
    val connected: (PlayerRemote) -> Unit,
    val failed: (Throwable) -> Unit,
)
