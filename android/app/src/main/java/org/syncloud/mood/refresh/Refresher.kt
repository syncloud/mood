package org.syncloud.mood.refresh

fun interface Refresher {
    suspend fun refresh()
}
