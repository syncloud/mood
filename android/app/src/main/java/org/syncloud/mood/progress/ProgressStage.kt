package org.syncloud.mood.progress

import org.syncloud.mood.engine.recommend.Activity
import org.syncloud.mood.engine.recommend.Phase

data class ProgressStage(
    val title: String,
    val doing: String,
    val detail: String,
    val done: Int = 0,
    val total: Int = 0,
) {

    val counted: Boolean
        get() = total > 0

    val shown: Int
        get() = done.coerceIn(0, total)

    val fraction: Float?
        get() = if (counted) shown.toFloat() / total else null

    val count: String
        get() = if (counted) "$shown of $total analysed" else ""

    companion object {
        fun of(activity: Activity): ProgressStage? = when (activity.phase) {
            Phase.IDLE -> null
            Phase.LIBRARY -> ProgressStage(
                title = "Reading your liked songs",
                doing = "reading your liked songs",
                detail = "Getting your liked songs, top songs and recent plays from Spotify.",
            )
            Phase.TASTE -> ProgressStage(
                title = "Listening to your liked songs",
                doing = "analysing your liked songs",
                detail = "The 30-second preview of each one is analysed on this phone to learn what you like.",
                done = activity.done,
                total = activity.total,
            )
            Phase.CANDIDATES -> ProgressStage(
                title = "Finding new songs like them",
                doing = "finding new songs",
                detail = "Asking ListenBrainz, MusicBrainz and Deezer for songs and artists close to the ones you like.",
            )
            Phase.ANALYSIS -> ProgressStage(
                title = "Listening to new songs",
                doing = "analysing new songs",
                detail = "The 30-second preview of each one is analysed on this phone to place it on the cube and the circle.",
                done = activity.done,
                total = activity.total,
            )
            Phase.POOL -> ProgressStage(
                title = "Finishing up",
                doing = "finishing up",
                detail = "Matching the new songs on Spotify and looking up their year and popularity to place them on the cube and the circle.",
            )
            else -> ProgressStage(
                title = "Working",
                doing = "working",
                detail = "",
            )
        }
    }
}
