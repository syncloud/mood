package org.syncloud.mood.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.syncloud.mood.settings.MainView

@Composable
fun ChooseViewStep(current: MainView, onChoose: (MainView) -> Unit) {
    StepTitle("Choose a view")
    StepText("Two ways to pick what plays. Both use the same seven pairs of opposites, like Calm and Energetic or Retro and Modern.")
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ViewChoice(
            view = MainView.CUBE,
            name = "Cube",
            text = "Shows two pairs at a time, one across and one up, like Calm to Energetic and Melancholic to Happy. " +
                "Tap a spot to play songs from there: the nearer a word, the more of it. Swipe to turn the cube to other pairs.",
            tag = "view-choice-cube",
            selected = current == MainView.CUBE,
            onChoose = onChoose,
        )
        ViewChoice(
            view = MainView.CIRCLE,
            name = "Circle",
            text = "Shows all seven pairs around a ring, each word across from its opposite. " +
                "Tap the words you want, then the centre to play. Or draw a line through them and hold in the centre until the ring fills.",
            tag = "view-choice-circle",
            selected = current == MainView.CIRCLE,
            onChoose = onChoose,
        )
    }
    StepNote("Switch any time with the small cube or circle icon under the gear, top right.")
    MoreInfo("More") {
        StepNote("On the cube, the small grid at the top shows which two pairs are in front.")
        StepNote("On the circle, each word you pick counts in full and the pairs you leave out don't matter. Tap a word's opposite to swap it, or tap outside the ring to clear.")
    }
}
