package org.syncloud.mood.engine.mood

import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import org.syncloud.mood.engine.spotify.HttpBodies
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

class AccountsDispatcher : Dispatcher() {

    val forms = CopyOnWriteArrayList<String>()
    val authorizations = CopyOnWriteArrayList<String>()

    @Volatile
    var delayMillis = 0L

    override fun dispatch(request: RecordedRequest): MockResponse {
        if (request.path != TOKEN_PATH) return MockResponse().setResponseCode(404)
        forms += request.body.readUtf8()
        request.getHeader("Authorization")?.let { authorizations += it }
        return MockResponse()
            .setHeader("Content-Type", "application/json")
            .setBody(HttpBodies.load("spotify/token_login.json"))
            .setBodyDelay(delayMillis, TimeUnit.MILLISECONDS)
    }

    companion object {
        const val TOKEN_PATH = "/api/token"
    }
}
