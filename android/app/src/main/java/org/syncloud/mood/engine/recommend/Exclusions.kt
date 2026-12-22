package org.syncloud.mood.engine.recommend

import org.syncloud.mood.engine.spotify.Track
import org.syncloud.mood.engine.textkey.SimpleCase
import org.syncloud.mood.engine.textkey.TextKey

class Exclusions {

    private val uris = HashSet<String>()
    private val isrcs = HashSet<String>()
    private val tracks = HashSet<String>()

    fun addTrack(uri: String, isrc: String, artist: String, title: String) {
        if (uri.isNotEmpty()) uris += uri
        if (isrc.isNotEmpty()) isrcs += SimpleCase.upper(isrc)
        if (artist.isNotEmpty() && title.isNotEmpty()) tracks += TextKey.track(artist, title)
    }

    fun allows(c: Candidate): Boolean {
        if (c.key() in tracks) return false
        val isrc = c.isrc()
        return isrc.isEmpty() || SimpleCase.upper(isrc) !in isrcs
    }

    fun allowsTrack(t: Track): Boolean {
        if (t.uri in uris) return false
        if (t.externalIds.isrc.isNotEmpty() && SimpleCase.upper(t.externalIds.isrc) in isrcs) return false
        for (a in t.artists) {
            if (TextKey.track(a.name, t.name) in tracks) return false
        }
        return true
    }
}
