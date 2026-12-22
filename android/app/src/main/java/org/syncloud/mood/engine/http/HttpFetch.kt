package org.syncloud.mood.engine.http

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.OkHttpClient
import okhttp3.Request

object HttpFetch {

    suspend fun fetch(client: OkHttpClient, request: Request, limit: Long): HttpReply =
        suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(ReplyCallback(continuation, limit))
        }
}
