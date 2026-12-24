package org.syncloud.mood.previews

import org.syncloud.mood.catalogue.Catalogue
import org.syncloud.mood.catalogue.Previews
import org.syncloud.mood.catalogue.sound.Arranger
import java.io.File
import java.util.concurrent.Executors

fun main(args: Array<String>) {
    val assets = File(args.single())
    val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors().coerceIn(1, MAX_THREADS))
    try {
        PreviewRenderer(Arranger(Previews.SAMPLE_RATE), Mp3Encoder(Previews.SAMPLE_RATE, Previews.BITRATE_KBPS), pool).render(Catalogue.songs, assets)
    } finally {
        pool.shutdown()
    }
}

private const val MAX_THREADS = 4
