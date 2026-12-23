package org.syncloud.mood.engine.golden.world

import org.syncloud.mood.engine.cube.PlaylistApi

class WorldPlaylist : PlaylistApi {

    override suspend fun write(uris: List<String>): String = "spotify:playlist:now"
}
