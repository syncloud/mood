package org.syncloud.mood.engine.spotify

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SnapshotResponse(
    @SerialName("snapshot_id") val snapshotId: String = "",
)
