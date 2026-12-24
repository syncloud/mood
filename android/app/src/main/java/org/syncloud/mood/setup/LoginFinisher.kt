package org.syncloud.mood.setup

fun interface LoginFinisher {
    suspend fun finish(code: String, state: String): Boolean
}
