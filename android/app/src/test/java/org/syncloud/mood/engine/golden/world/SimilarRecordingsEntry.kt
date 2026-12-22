package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable
import org.syncloud.mood.engine.listenbrainz.SimilarRecording

@Serializable
data class SimilarRecordingsEntry(val mbid: String = "", val recordings: List<SimilarRecording> = emptyList())
