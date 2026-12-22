package org.syncloud.mood.progress

import org.syncloud.mood.engine.recommend.Activity

data class RefreshNotice(val text: String, val done: Int, val total: Int) {

    val indeterminate: Boolean
        get() = total <= 0

    companion object {
        fun of(activity: Activity): RefreshNotice = when (activity.phase) {
            "library" -> RefreshNotice("Syncing your liked songs and playlists", 0, 0)
            "candidates" -> RefreshNotice("Searching for new songs", 0, 0)
            "pool" -> RefreshNotice("Building your recommendations", 0, 0)
            "analysis" -> if (activity.total > 0) {
                RefreshNotice("Analysing previews ${activity.done}/${activity.total}", activity.done.coerceIn(0, activity.total), activity.total)
            } else {
                RefreshNotice("Analysing previews", 0, 0)
            }
            else -> RefreshNotice("Updating your music", 0, 0)
        }
    }
}
