package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.model.PoolTrack

object SongRefs {

    fun of(library: List<LibraryTrack>, pool: List<PoolTrack>): List<SongRef> =
        library.map { SongRef(it.uri, it.name, it.artist, it.isrc) } + pool.map { SongRef(it.uri, it.name, it.artist, it.isrc) }
}
