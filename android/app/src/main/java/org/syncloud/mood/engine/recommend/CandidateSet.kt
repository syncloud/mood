package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.deezer.Track
import org.syncloud.mood.engine.textkey.TextKey
import org.syncloud.mood.engine.textkey.Whitespace

class CandidateSet {

    private val lock = Any()
    private val items = HashMap<String, Candidate>()
    private val order = mutableListOf<String>()

    fun add(artist: String, title: String, recordingMbid: String, via: String, seed: String, weight: Double): Candidate? {
        val cleanArtist = Whitespace.trim(artist)
        val cleanTitle = Whitespace.trim(title)
        if (cleanArtist.isEmpty() || cleanTitle.isEmpty()) return null
        synchronized(lock) {
            val key = TextKey.track(cleanArtist, cleanTitle)
            val c = items.getOrPut(key) {
                order += key
                Candidate(artist = cleanArtist, title = cleanTitle, via = via)
            }
            c.votes += weight
            if (c.recordingMbid.isEmpty()) c.recordingMbid = recordingMbid
            if (seed.isNotEmpty() && c.seeds.size < MAX_SEED_LABELS && seed !in c.seeds) c.seeds += seed
            return c
        }
    }

    fun addDeezer(track: Track, via: String, seed: String, weight: Double): Candidate? {
        val c = add(track.artist.name, track.title, "", via, seed, weight)
        if (c == null || track.id == 0L) return c
        synchronized(lock) {
            if (!c.hasDeezer) {
                c.deezer = track
                c.hasDeezer = true
            }
        }
        return c
    }

    fun size(): Int = synchronized(lock) { items.size }

    fun ranked(): List<Candidate> = synchronized(lock) {
        order.map { items.getValue(it) }.sortedWith { a, b -> Weights.compareDescending(a.votes, b.votes) }
    }

    private companion object {
        const val MAX_SEED_LABELS = 5
    }
}
