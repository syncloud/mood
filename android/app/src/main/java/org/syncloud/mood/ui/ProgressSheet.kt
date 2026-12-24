package org.syncloud.mood.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.syncloud.mood.progress.ProgressStage
import org.syncloud.mood.ui.cube.CubePalette
import org.syncloud.mood.ui.setup.StepHeading
import org.syncloud.mood.ui.setup.StepNote

@Composable
fun ProgressSheet(stage: ProgressStage, firstRunDone: Boolean, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CubePalette.panel,
        border = BorderStroke(1.dp, CubePalette.onSurface.copy(alpha = 0.1f)),
        modifier = modifier.widthIn(max = SHEET_WIDTH).testTag("progress-sheet"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 4.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(end = 8.dp)) {
                StepHeading(ProgressText.heading(firstRunDone))
                StageProgress(stage)
                if (stage.detail.isNotEmpty()) StepNote(stage.detail)
                StepNote(ProgressText.REFRESHES)
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onClose, modifier = Modifier.testTag("progress-sheet-close")) {
                    Text("CLOSE", color = CubePalette.muted, fontSize = 12.sp, letterSpacing = 1.sp)
                }
            }
        }
    }
}

private val SHEET_WIDTH = 340.dp
