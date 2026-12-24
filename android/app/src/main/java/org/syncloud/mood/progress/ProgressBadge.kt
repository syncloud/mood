package org.syncloud.mood.progress

import org.syncloud.mood.engine.recommend.Activity

data class ProgressBadge(val label: String, val fraction: Float?) {

    companion object {
        fun of(activity: Activity): ProgressBadge? = when (activity.phase) {
            "" -> null
            "library" -> ProgressBadge("Syncing", null)
            "candidates" -> ProgressBadge("Searching", null)
            "pool" -> ProgressBadge("Building", null)
            "taste", "analysis" -> if (activity.total > 0) {
                ProgressBadge("${activity.done}/${activity.total}", (activity.done.toFloat() / activity.total).coerceIn(0f, 1f))
            } else {
                ProgressBadge("Analysing", null)
            }
            else -> ProgressBadge("Working", null)
        }
    }
}
