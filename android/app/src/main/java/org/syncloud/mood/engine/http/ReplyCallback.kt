package org.syncloud.mood.engine.http

import kotlinx.coroutines.CancellableContinuation
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import okio.Buffer
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class ReplyCallback(private val continuation: CancellableContinuation<HttpReply>, private val limit: Long) : Callback {

    override fun onFailure(call: Call, e: IOException) {
        continuation.resumeWithException(e)
    }

    override fun onResponse(call: Call, response: Response) {
        val reply = try {
            response.use { HttpReply(it.code, it.headers, read(it)) }
        } catch (e: IOException) {
            continuation.resumeWithException(e)
            return
        }
        continuation.resume(reply)
    }

    private fun read(response: Response): ByteArray {
        val source = response.body?.source() ?: return ByteArray(0)
        val buffer = Buffer()
        while (buffer.size <= limit) {
            val read = source.read(buffer, minOf(CHUNK, limit + 1 - buffer.size))
            if (read == -1L) return buffer.readByteArray()
        }
        throw BodyTooLargeException(limit)
    }

    private companion object {
        const val CHUNK = 8192L
    }
}
