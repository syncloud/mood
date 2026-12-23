package org.syncloud.mood.ui

import org.syncloud.mood.engine.recommend.Activity
import org.syncloud.mood.progress.ProgressStage

object NoSongsText {

    fun of(activity: Activity, firstRunDone: Boolean, cube: Boolean): String {
        val stage = ProgressStage.of(activity)
        return when {
            stage != null && stage.counted -> "No songs here yet, still ${stage.doing} (${stage.shown} of ${stage.total})"
            stage != null -> "No songs here yet, still ${stage.doing}"
            !firstRunDone -> "No songs here yet, the first run hasn't finished"
            cube -> "No songs near this spot, try another or turn the cube"
            else -> "No songs for these words, try fewer words"
        }
    }
}
