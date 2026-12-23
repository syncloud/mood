package org.syncloud.mood.analysis

object HeadSpecs {

    const val EFFNET_FILE = "discogs-effnet-bsdynamic-1"

    val ALL = listOf(
        HeadSpec("relaxed", "mood_relaxed-discogs-effnet-1", "relaxed"),
        HeadSpec("aggressive", "mood_aggressive-discogs-effnet-1", "aggressive"),
        HeadSpec("happy", "mood_happy-discogs-effnet-1", "happy"),
        HeadSpec("sad", "mood_sad-discogs-effnet-1", "sad"),
        HeadSpec("danceability", "danceability-discogs-effnet-1", "danceable"),
        HeadSpec("acoustic", "mood_acoustic-discogs-effnet-1", "acoustic"),
        HeadSpec("electronic", "mood_electronic-discogs-effnet-1", "electronic"),
        HeadSpec("instrumental", "voice_instrumental-discogs-effnet-1", "instrumental"),
    )
}
