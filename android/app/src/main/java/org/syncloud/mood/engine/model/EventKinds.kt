package org.syncloud.mood.engine.model

object EventKinds {
    const val PLAY = "play"
    const val SKIP = "skip"
    const val COMPLETE = "complete"
    const val LIKE = "like"
    const val UNLIKE = "unlike"
    const val DISLIKE = "dislike"

    fun isKind(kind: String): Boolean = when (kind) {
        PLAY, SKIP, COMPLETE, LIKE, UNLIKE, DISLIKE -> true
        else -> false
    }
}
