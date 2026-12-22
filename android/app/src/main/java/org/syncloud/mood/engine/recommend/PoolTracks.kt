package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.model.PoolTrack
import org.syncloud.mood.engine.model.ReleaseYear
import org.syncloud.mood.engine.spotify.Track
import java.time.Instant

object PoolTracks {

    fun of(t: Track, c: Candidate, isrc: String): PoolTrack = PoolTrack(
        uri = t.uri,
        name = t.name,
        artist = ArtistNames.of(t),
        album = t.album.name,
        imageUrl = t.imageUrl(),
        isrc = isrc,
        vectorKey = c.vectorKey(),
        via = c.via,
        releaseYear = ReleaseYear.of(t.album.releaseDate),
        updatedAt = Instant.EPOCH,
    )
}
