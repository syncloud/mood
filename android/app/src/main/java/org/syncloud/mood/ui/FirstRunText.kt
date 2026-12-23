package org.syncloud.mood.ui

object FirstRunText {

    fun title(firstRun: FirstRun): String = when (firstRun) {
        FirstRun.RUNNING -> "Getting to know your music"
        FirstRun.FAILED -> "The first run stopped"
        FirstRun.WAITING -> "Waiting to start"
        FirstRun.NONE -> ""
    }

    fun body(firstRun: FirstRun, lastError: String): String = when (firstRun) {
        FirstRun.RUNNING -> WHAT
        FirstRun.FAILED -> "${RunFailure.text(lastError)} It tries again by itself later, or you can try now."
        FirstRun.WAITING -> "$WHAT It hasn't started yet."
        FirstRun.NONE -> ""
    }

    fun notes(firstRun: FirstRun): List<String> = when (firstRun) {
        FirstRun.RUNNING -> listOf(PLAYABLE, BACKGROUND)
        else -> emptyList()
    }

    fun more(firstRun: FirstRun, lastError: String): List<String> = when (firstRun) {
        FirstRun.NONE -> emptyList()
        FirstRun.FAILED -> listOf(NETWORK, ProgressText.LATER, "Details: $lastError")
        else -> listOf(NETWORK, ProgressText.LATER)
    }

    fun action(firstRun: FirstRun): String = when (firstRun) {
        FirstRun.FAILED -> "Try again"
        FirstRun.WAITING -> "Start now"
        else -> ""
    }

    private const val WHAT = "The first run learns your taste from your liked songs and finds new songs like them, listening to a 30-second preview of each on this phone."
    private const val PLAYABLE = "Liked songs become playable as they are analysed, new songs once the run is done."
    private const val BACKGROUND = "It takes a while, and you can leave the app: it carries on in the background."
    private const val NETWORK = "It is best on Wi-Fi with the phone charging: it downloads hundreds of previews and keeps the processor busy."
}
