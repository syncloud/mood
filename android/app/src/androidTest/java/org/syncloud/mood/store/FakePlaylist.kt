package org.syncloud.mood.store

data class FakePlaylist(val id: String, val name: String, val items: List<String> = emptyList()) {
    val uri: String
        get() = "spotify:playlist:$id"
}
