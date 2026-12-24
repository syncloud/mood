package org.syncloud.mood.player

import com.spotify.protocol.types.Album
import com.spotify.protocol.types.Artist
import com.spotify.protocol.types.ImageUri
import com.spotify.protocol.types.PlayerState
import com.spotify.protocol.types.Track

object PlayerStates {

    fun playing(uri: String, name: String, positionMs: Long = 0L): PlayerState {
        val artist = Artist("Nina Simone", "spotify:artist:nina")
        val track = Track(
            artist,
            listOf(artist),
            Album("Pastel Blues", "spotify:album:pastel"),
            DURATION_MS,
            name,
            uri,
            ImageUri("spotify:image:$name"),
            false,
            false,
        )
        return PlayerState(track, false, 1f, positionMs, null, null)
    }

    private const val DURATION_MS = 200_000L
}
