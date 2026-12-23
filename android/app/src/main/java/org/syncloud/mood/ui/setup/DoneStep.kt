package org.syncloud.mood.ui.setup

import androidx.compose.runtime.Composable
import org.syncloud.mood.settings.MainView

@Composable
fun DoneStep(mainView: MainView) {
    val view = if (mainView == MainView.CUBE) "cube" else "circle"
    StepTitle("All set")
    StepText("Getting to know your music has started. The first time takes a while.")
    StepNote("Press Start to open the $view. Until the first songs are ready, it shows what is happening and how far it has got.")
}
