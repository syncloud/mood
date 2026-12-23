package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class RunOptions(
    val playlistName: String = "",
    val playlistSize: Int = 0,
    val libraryLimit: Int = 0,
    val seedEmbedLimit: Int = 0,
    val candidateEmbedLimit: Int = 0,
    val seedSample: Int = 0,
    val artistSample: Int = 0,
    val perSeed: Int = 0,
    val perArtist: Int = 0,
    val analysisWorkers: Int = 0,
    val poolSize: Int = 0,
)
