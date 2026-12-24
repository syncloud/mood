package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.model.PoolTrack

object FeatureKeys {

    fun of(library: List<LibraryTrack>, pool: List<PoolTrack>): List<String> =
        library.map { it.uri } + pool.map { it.vectorKey }
}
