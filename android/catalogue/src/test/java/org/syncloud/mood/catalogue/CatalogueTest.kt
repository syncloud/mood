package org.syncloud.mood.catalogue

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogueTest {

    private val songs = Catalogue.songs

    @Test
    fun songsAndArtistsAreUnique() {
        assertEquals(songs.size, songs.map { it.number }.toSet().size)
        assertEquals(songs.size, songs.map { it.title }.toSet().size)
        assertEquals(Catalogue.artists.size, Catalogue.artists.map { it.name }.toSet().size)
        assertEquals(Catalogue.artists.size, Catalogue.artists.map { it.number }.toSet().size)
    }

    @Test
    fun everyLibraryArtistLeadsToNewMusic() {
        val library = songs.filter { it.saved }.map { it.artist }.toSet()

        assertEquals(library, Catalogue.similar.keys)
        for (artist in library) {
            val found = Catalogue.similar.getValue(artist).flatMap { Catalogue.songsBy(it) }
            assertTrue(artist.name, found.isNotEmpty() && found.none { it.saved })
        }
    }

    @Test
    fun everyNewSongCanBeFound() {
        val reachable = Catalogue.similar.values.flatten().toSet()

        for (song in songs.filter { !it.saved }) {
            assertTrue(song.title, song.artist in reachable)
        }
    }

    @Test
    fun theLibraryMixesVocalsAndInstrumentals() {
        val library = songs.filter { it.saved }

        assertTrue(library.count { it.vocal } >= 5)
        assertTrue(library.count { !it.vocal } >= 5)
        assertTrue(library.map { it.style }.toSet().size >= 6)
    }
}
