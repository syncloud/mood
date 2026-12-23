package org.syncloud.mood.store

import android.graphics.Bitmap
import android.os.Handler
import com.spotify.protocol.types.ImageUri
import com.spotify.protocol.types.PlayerContext
import com.spotify.protocol.types.PlayerOptions
import com.spotify.protocol.types.PlayerRestrictions
import com.spotify.protocol.types.PlayerState
import com.spotify.protocol.types.Track
import org.syncloud.mood.catalogue.Song
import org.syncloud.mood.player.PlayerRemote
import com.spotify.protocol.types.Album as RemoteAlbum
import com.spotify.protocol.types.Artist as RemoteArtist

class FakePlayerRemote(
    private val account: FakeAccount,
    private val catalogue: FakeCatalogue,
    private val covers: CoverArt,
    private val main: Handler,
    private val clock: () -> Long,
) : PlayerRemote {

    private val stateListeners = mutableListOf<(PlayerState) -> Unit>()
    private val contextListeners = mutableListOf<(PlayerContext) -> Unit>()
    private var connected = false

    @Volatile
    private var queue: List<Song> = emptyList()

    @Volatile
    private var index = 0

    @Volatile
    private var paused = true
    private var positionMs = 0L
    private var sinceMs = 0L
    private var context = PlayerContext()

    override val isConnected: Boolean
        get() = connected

    @Volatile
    var plays = 0
        private set

    val playing: Song?
        get() = queue.getOrNull(index)?.takeIf { !paused }

    fun open() {
        connected = true
    }

    override fun play(uri: String) {
        val songs = if (uri.startsWith(PLAYLIST)) account.items(uri).mapNotNull(catalogue::byTrackUri) else listOfNotNull(catalogue.byTrackUri(uri))
        queue = songs
        index = 0
        positionMs = 0
        sinceMs = clock()
        paused = songs.isEmpty()
        val title = account.playlists().firstOrNull { it.uri == uri }?.name ?: songs.firstOrNull()?.title.orEmpty()
        context = PlayerContext(uri, title, "", if (uri.startsWith(PLAYLIST)) "playlist" else "track")
        contextListeners.toList().forEach { listener -> main.post { listener(context) } }
        plays++
        publish()
    }

    override fun resume() {
        if (!paused || queue.isEmpty()) return
        sinceMs = clock()
        paused = false
        publish()
    }

    override fun pause() {
        if (paused) return
        positionMs = position()
        paused = true
        publish()
    }

    override fun skipNext() {
        if (queue.isEmpty()) return
        index = (index + 1) % queue.size
        positionMs = 0
        sinceMs = clock()
        paused = false
        publish()
    }

    override fun addToLibrary(uri: String, saved: () -> Unit, failed: (Throwable) -> Unit) {
        account.like(uri)
        main.post(saved)
    }

    override fun removeFromLibrary(uri: String, saved: () -> Unit, failed: (Throwable) -> Unit) {
        account.unlike(uri)
        main.post(saved)
    }

    override fun libraryState(uri: String, result: (Boolean) -> Unit) {
        val liked = account.contains(uri)
        main.post { result(liked) }
    }

    override fun image(imageUri: String, result: (Bitmap) -> Unit) {
        val album = catalogue.albums.firstOrNull { catalogue.imageUri(it) == imageUri } ?: return
        val bitmap = covers.bitmap(album)
        main.post { result(bitmap) }
    }

    override fun subscribeToPlayerState(event: (PlayerState) -> Unit, ended: (Throwable) -> Unit) {
        stateListeners += event
        val current = state()
        main.post { event(current) }
    }

    override fun subscribeToPlayerContext(event: (PlayerContext) -> Unit) {
        contextListeners += event
        val current = context
        main.post { event(current) }
    }

    override fun disconnect() {
        stateListeners.clear()
        contextListeners.clear()
        connected = false
    }

    private fun publish() {
        val current = state()
        stateListeners.toList().forEach { listener -> main.post { listener(current) } }
    }

    private fun position(): Long = if (paused) positionMs else positionMs + (clock() - sinceMs)

    private fun state(): PlayerState {
        val song = queue.getOrNull(index)
        return PlayerState(song?.let(::track), paused || song == null, 1f, position(), PlayerOptions.DEFAULT, PlayerRestrictions.DEFAULT)
    }

    private fun track(song: Song): Track {
        val artist = RemoteArtist(song.artist.name, "spotify:artist:" + catalogue.spotifyArtistId(song.artist))
        return Track(
            artist,
            listOf(artist),
            RemoteAlbum(song.album.title, "spotify:album:" + catalogue.spotifyAlbumId(song.album)),
            song.seconds * 1000L,
            song.title,
            catalogue.trackUri(song),
            ImageUri(catalogue.imageUri(song.album)),
            false,
            false,
        )
    }

    private companion object {
        const val PLAYLIST = "spotify:playlist:"
    }
}
