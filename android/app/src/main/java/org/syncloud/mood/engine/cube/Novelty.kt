package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.model.Event
import org.syncloud.mood.engine.model.EventKinds
import org.syncloud.mood.engine.model.LibraryTrack
import org.syncloud.mood.engine.recommend.Via

class Novelty(library: List<LibraryTrack>, events: List<Event>) {

    private val library = HashSet<String>(library.size)
    private val liked = HashMap<String, Int>()
    private val positive = HashSet<String>()
    private val negative = HashSet<String>()

    init {
        for (t in library) {
            this.library += t.uri
            val key = Keys.artist(t.artist)
            liked[key] = (liked[key] ?: 0) + 1
        }
        for (ev in events) {
            val key = Keys.artist(ev.artist)
            when {
                ev.kind == EventKinds.LIKE || ev.kind == EventKinds.COMPLETE -> positive += key
                ev.kind == EventKinds.DISLIKE || (ev.kind == EventKinds.SKIP && ev.positionMs < EARLY_SKIP_MS) -> negative += key
            }
        }
    }

    fun of(uri: String, artist: String, via: String): Double? {
        val key = Keys.artist(artist)
        if (uri in library) return LIBRARY
        val count = liked[key] ?: 0
        return when {
            count >= FAVOURITE_LIKES -> FAVOURITE
            count > 0 || key in positive -> KNOWN
            key in negative -> null
            via == Via.LISTENBRAINZ_ARTIST || via == Via.DEEZER_ARTIST -> SIMILAR
            else -> NEW
        }
    }

    companion object {
        const val EARLY_SKIP_MS = 30000L
        private const val FAVOURITE_LIKES = 3
        private const val LIBRARY = 0.0
        private const val FAVOURITE = 0.25
        private const val KNOWN = 0.5
        private const val SIMILAR = 0.75
        private const val NEW = 1.0
    }
}
