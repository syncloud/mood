package org.syncloud.mood.engine.spotify

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.time.InstantSerializer
import org.syncloud.mood.engine.time.Instants
import java.time.Instant

@Serializable
data class SavedTrack(
    @Serializable(with = InstantSerializer::class) @SerialName("added_at") val addedAt: Instant = Instants.ZERO,
    val track: Track = Track(),
)
