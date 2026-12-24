package org.syncloud.mood.events

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class EventKind(val key: String) {
    @SerialName("play") PLAY("play"),
    @SerialName("skip") SKIP("skip"),
    @SerialName("complete") COMPLETE("complete"),
    @SerialName("like") LIKE("like"),
    @SerialName("unlike") UNLIKE("unlike"),
    @SerialName("dislike") DISLIKE("dislike"),
}
