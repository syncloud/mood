package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.musicbrainz.Artist

@Serializable
data class MbArtistEntry(val name: String = "", val artist: Artist = Artist())
