package org.syncloud.mood.store

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest

fun interface Route {
    fun answer(request: RecordedRequest): MockResponse?
}
