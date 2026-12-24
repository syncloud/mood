package org.syncloud.mood.engine.cube

class FakePlaylist(private val error: Exception? = null, private val journal: MutableList<String>? = null) : PlaylistApi {

    val written = mutableListOf<List<String>>()

    override suspend fun write(uris: List<String>): String {
        journal?.add("playlist")
        error?.let { throw it }
        written += uris
        return "spotify:playlist:now"
    }
}
