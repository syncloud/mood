package org.syncloud.mood.engine.cube

interface PlaylistApi {
    suspend fun write(uris: List<String>): String
}
