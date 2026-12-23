package org.syncloud.mood.store

import android.content.res.AssetManager
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import org.syncloud.mood.catalogue.Previews
import java.io.FileNotFoundException
import java.util.concurrent.atomic.AtomicInteger

class FakeMedia(private val assets: AssetManager, private val catalogue: FakeCatalogue, private val covers: CoverArt) : Route {

    private val previews = AtomicInteger()

    val previewsServed: Int
        get() = previews.get()

    override fun answer(request: RecordedRequest): MockResponse? {
        val path = request.requestUrl?.encodedPath ?: return null
        if (!path.startsWith(PREFIX) || request.method != "GET") return null
        val file = path.removePrefix(PREFIX)
        return when {
            file.startsWith(Previews.DIRECTORY + "/") -> preview(file)
            file.startsWith(COVERS) -> cover(file.removePrefix(COVERS).removeSuffix(".png").toInt())
            else -> null
        }
    }

    private fun preview(file: String): MockResponse =
        try {
            Replies.bytes("audio/mpeg", assets.open(file).use { it.readBytes() }).also { previews.incrementAndGet() }
        } catch (e: FileNotFoundException) {
            throw IllegalStateException("the test APK has no $file; did :previews:render run?", e)
        }

    private fun cover(number: Int): MockResponse {
        val album = catalogue.albums.firstOrNull { it.number == number } ?: return Replies.status(404)
        return Replies.bytes("image/png", covers.png(album))
    }

    private companion object {
        const val PREFIX = "/media/"
        const val COVERS = "covers/"
    }
}
