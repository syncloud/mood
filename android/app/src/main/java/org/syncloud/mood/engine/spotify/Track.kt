package org.syncloud.mood.engine.spotify

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Track(
    val id: String = "",
    val uri: String = "",
    val name: String = "",
    val type: String = "",
    @SerialName("duration_ms") val durationMs: Int = 0,
    @SerialName("is_local") val isLocal: Boolean = false,
    val artists: List<Artist> = emptyList(),
    val album: Album = Album(),
    @SerialName("external_ids") val externalIds: ExternalIds = ExternalIds(),
) {

    fun firstArtist(): String = if (artists.isEmpty()) "" else artists[0].name

    fun imageUrl(): String {
        var best = ""
        var bestDistance = -1
        for (img in album.images) {
            var distance = img.width - 300
            if (distance < 0) distance = -distance
            if (bestDistance < 0 || distance < bestDistance) {
                best = img.url
                bestDistance = distance
            }
        }
        return best
    }

    fun playable(): Boolean = !isLocal && uri != "" && (type == "" || type == "track")
}
