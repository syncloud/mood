package org.syncloud.mood.engine.recommend

import java.time.Duration

data class Options(
    val playlistName: String = "Syncloud Mood",
    val playlistSize: Int = 50,
    val libraryLimit: Int = 5000,
    val seedEmbedLimit: Int = 300,
    val candidateEmbedLimit: Int = 500,
    val seedSample: Int = 60,
    val artistSample: Int = 16,
    val perSeed: Int = 25,
    val perArtist: Int = 4,
    val analysisWorkers: Int = 4,
    val poolSize: Int = 450,
    val poolMaxRows: Int = 2000,
    val poolMaxAge: Duration = Duration.ofDays(30),
    val analysisCacheRows: Int = 2000,
    val failureMaxAge: Duration = Duration.ofDays(90),
    val mbidMaxAge: Duration = Duration.ofDays(90),
    val recommendationMaxAge: Duration = Duration.ofDays(90),
    val playEventMaxAge: Duration = Duration.ofDays(365),
    val vectorConversionBatch: Int = 500,
    val vacuumReserveBytes: Long = 64L * 1024 * 1024,
)
