package org.syncloud.mood.store

import android.util.Log
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest

class FakeServices(private val routes: List<Route>) : Dispatcher() {

    private val unexpected = mutableListOf<String>()

    val problems: List<String>
        get() = synchronized(unexpected) { unexpected.toList() }

    override fun dispatch(request: RecordedRequest): MockResponse {
        val reply = try {
            routes.firstNotNullOfOrNull { it.answer(request) }
        } catch (e: RuntimeException) {
            Log.e(TAG, "fake service failed on ${request.method} ${request.path}", e)
            remember("${request.method} ${request.path}: ${e.message}")
            return Replies.status(500)
        }
        if (reply == null) {
            Log.w(TAG, "no fake service for ${request.method} ${request.path}")
            remember("${request.method} ${request.path}: no fake service")
            return Replies.status(404)
        }
        return reply
    }

    private fun remember(problem: String) {
        synchronized(unexpected) { unexpected += problem }
    }

    private companion object {
        const val TAG = "StoreFakes"
    }
}
