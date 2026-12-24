package org.syncloud.mood.catalogue

object Previews {

    const val DIRECTORY = "previews"
    const val SECONDS = 30
    const val SAMPLE_RATE = 44_100
    const val BITRATE_KBPS = 96

    fun path(song: Song): String = "$DIRECTORY/${song.number}.mp3"
}
