package org.syncloud.mood.engine.golden.pure

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.deezer.Track as DeezerTrack

@Serializable
data class EnrichCase(
    val now: String = "",
    val byIsrc: List<IsrcTrack> = emptyList(),
    val search: List<TrackSearch> = emptyList(),
    val tracks: List<DeezerTrack> = emptyList(),
    val mbByIsrc: List<IsrcRecordings> = emptyList(),
    val mbSearch: List<RecordingSearch> = emptyList(),
    val mbNil: Boolean = false,
    val songs: List<SongRefRow> = emptyList(),
    val known: List<SongMetaRow> = emptyList(),
    val limit: Int = 0,
    val done: Int = 0,
    val failed: Boolean = false,
    val stored: List<SongMetaRow> = emptyList(),
)
