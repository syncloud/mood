package org.syncloud.mood.previews

import org.syncloud.mood.catalogue.Previews
import org.syncloud.mood.catalogue.Song
import org.syncloud.mood.catalogue.sound.Arranger
import java.io.File
import java.util.concurrent.ExecutorService

class PreviewRenderer(
    private val arranger: Arranger,
    private val encoder: Mp3Encoder,
    private val pool: ExecutorService,
) {

    fun render(songs: List<Song>, assets: File) {
        File(assets, Previews.DIRECTORY).mkdirs()
        songs
            .map { song -> pool.submit { File(assets, Previews.path(song)).writeBytes(encoder.encode(arranger.render(song, Previews.SECONDS))) } }
            .forEach { it.get() }
    }
}
