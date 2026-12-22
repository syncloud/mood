package org.syncloud.mood.ui.setup

import androidx.compose.runtime.Composable

@Composable
fun DoneStep() {
    StepTitle("All set")
    StepText("Analysing your music. The ring in the top-left corner shows progress.")
    MoreInfo("More") {
        StepNote("The first run takes a while: every new song's preview is analysed on this phone. It is fastest on Wi-Fi while charging. After that the recommendations refresh once a day on Wi-Fi.")
    }
}
