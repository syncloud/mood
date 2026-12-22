package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.listenbrainz.SimilarArtist

@Serializable
data class SimilarArtistsEntry(val mbid: String = "", val artists: List<SimilarArtist> = emptyList())
