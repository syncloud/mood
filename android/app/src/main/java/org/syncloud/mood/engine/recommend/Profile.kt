package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.spotify.Track

data class Profile(
    val seeds: List<Seed>,
    val artists: List<ArtistRef>,
    val library: List<LibraryTrack>,
    val recent: List<Track>,
)
