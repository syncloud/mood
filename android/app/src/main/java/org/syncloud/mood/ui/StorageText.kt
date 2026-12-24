package org.syncloud.mood.ui

import org.syncloud.mood.engine.storage.StorageStats
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

object StorageText {

    fun of(stats: StorageStats, locale: Locale): String {
        val songs = NumberFormat.getIntegerInstance(locale).format(stats.songs)
        val noun = if (stats.songs == 1L) "song" else "songs"
        return "${size(stats.bytes, locale)} · $songs $noun analysed"
    }

    private fun size(bytes: Long, locale: Locale): String {
        val megabytes = bytes / BYTES_PER_MEGABYTE
        if (megabytes < WHOLE_MEGABYTES) return String.format(locale, "%.1f MB", megabytes)
        return "${NumberFormat.getIntegerInstance(locale).format(megabytes.roundToLong())} MB"
    }

    private const val BYTES_PER_MEGABYTE = 1_000_000.0
    private const val WHOLE_MEGABYTES = 10.0
}
