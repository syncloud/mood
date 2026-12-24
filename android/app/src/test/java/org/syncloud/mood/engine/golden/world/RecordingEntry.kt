package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.musicbrainz.Recording

@Serializable
data class RecordingEntry(val isrc: String = "", val recording: Recording = Recording())
