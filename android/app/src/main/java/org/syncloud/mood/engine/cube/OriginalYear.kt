package org.syncloud.mood.engine.cube

import org.syncloud.mood.engine.model.ReleaseYear
import org.syncloud.mood.engine.musicbrainz.Recording
import org.syncloud.mood.engine.textkey.TextKey

object OriginalYear {

    fun of(byIsrc: List<Recording>, found: List<Recording>, artist: String, title: String): Int {
        var earliest = 0
        for (r in byIsrc) earliest = Years.earliest(earliest, ReleaseYear.of(r.firstReleaseDate))
        val wantTitle = TextKey.title(title)
        val wantArtist = TextKey.artist(artist)
        for (r in found) {
            if (TextKey.title(r.title) != wantTitle || !creditedTo(r, wantArtist)) continue
            earliest = Years.earliest(earliest, ReleaseYear.of(r.firstReleaseDate))
        }
        return earliest
    }

    private fun creditedTo(r: Recording, artistKey: String): Boolean =
        r.artistCredit.any { TextKey.artist(it.name) == artistKey || TextKey.artist(it.artist.name) == artistKey }
}
