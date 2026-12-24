package org.syncloud.mood.engine.spotify

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.time.InstantSerializer
import org.syncloud.mood.engine.time.Instants
import java.time.Instant

@Serializable
data class PlayHistory(
    val track: Track = Track(),
    @Serializable(with = InstantSerializer::class) @SerialName("played_at") val playedAt: Instant = Instants.ZERO,
)
