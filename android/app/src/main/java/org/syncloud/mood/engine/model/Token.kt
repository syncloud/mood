package org.syncloud.mood.engine.model

import java.time.Instant

data class Token(
    val accessToken: String = "",
    val refreshToken: String = "",
    val expiresAt: Instant = Instant.EPOCH,
)
