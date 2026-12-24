package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.spotify.Artist
import org.syncloud.mood.engine.spotify.PlayHistory
import org.syncloud.mood.engine.spotify.Playlist
import org.syncloud.mood.engine.spotify.SavedTrack
import org.syncloud.mood.engine.spotify.Track
import org.syncloud.mood.engine.deezer.Artist as DeezerArtist
import org.syncloud.mood.engine.deezer.Track as DeezerTrack

@Serializable
data class RunWorld(
    val saved: List<SavedTrack> = emptyList(),
    val tops: List<Track> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val recent: List<PlayHistory> = emptyList(),
    val catalog: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val followed: Boolean = false,
    val settings: List<KeyValue> = emptyList(),
    val events: List<EventRow> = emptyList(),
    val deezerTracks: List<DeezerTrack> = emptyList(),
    val deezerArtists: List<DeezerArtist> = emptyList(),
    val related: List<RelatedEntry> = emptyList(),
    val top: List<TopEntry> = emptyList(),
    val recordings: List<RecordingEntry> = emptyList(),
    val mbArtists: List<MbArtistEntry> = emptyList(),
    val similarRecordings: List<SimilarRecordingsEntry> = emptyList(),
    val similarArtists: List<SimilarArtistsEntry> = emptyList(),
    val spotifyIds: List<SpotifyIdsEntry> = emptyList(),
    val previews: List<PreviewEntry> = emptyList(),
)
