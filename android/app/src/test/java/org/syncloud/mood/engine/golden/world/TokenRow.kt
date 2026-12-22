package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class TokenRow(val accessToken: String = "", val refreshToken: String = "", val expiresAt: String = "")
