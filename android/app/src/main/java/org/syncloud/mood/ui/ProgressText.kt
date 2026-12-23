package org.syncloud.mood.ui

object ProgressText {

    fun heading(firstRunDone: Boolean): String = if (firstRunDone) "Refreshing your music" else "First run"

    const val REFRESHES = "Refreshes run once a day on Wi-Fi to find new songs. You can keep playing while they run."
    const val LATER = "After the first run it refreshes once a day on Wi-Fi in the background, and you can keep playing meanwhile. Songs already analysed are kept, so refreshes only listen to new ones."
}
