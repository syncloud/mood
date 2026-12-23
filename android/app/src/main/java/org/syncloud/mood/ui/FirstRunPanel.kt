package org.syncloud.mood.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.syncloud.mood.progress.ProgressStage
import org.syncloud.mood.ui.cube.CubePalette
import org.syncloud.mood.ui.setup.PrimaryButton
import org.syncloud.mood.ui.setup.StepNote

@Composable
fun FirstRunPanel(
    firstRun: FirstRun,
    stage: ProgressStage?,
    lastError: String,
    onAction: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var more by rememberSaveable { mutableStateOf(false) }
    val action = FirstRunText.action(firstRun)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CubePalette.panel,
        border = BorderStroke(1.dp, CubePalette.onSurface.copy(alpha = 0.1f)),
        modifier = modifier.widthIn(max = PANEL_WIDTH).testTag("first-run-panel"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 12.dp, top = 20.dp, bottom = 8.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(end = 8.dp)) {
                Text(
                    FirstRunText.title(firstRun),
                    color = CubePalette.onSurface,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("first-run-title"),
                )
                Text(
                    FirstRunText.body(firstRun, lastError),
                    color = CubePalette.onSurface.copy(alpha = 0.86f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
                if (stage != null) StageProgress(stage)
                FirstRunText.notes(firstRun).forEach { StepNote(it) }
                if (more) FirstRunText.more(firstRun, lastError).forEach { StepNote(it) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { more = !more }, modifier = Modifier.testTag("first-run-more")) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("MORE", color = CubePalette.muted, fontSize = 12.sp, letterSpacing = 1.sp)
                        Text("▾", color = CubePalette.muted, fontSize = 12.sp, modifier = Modifier.rotate(if (more) 180f else 0f))
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onHide, modifier = Modifier.testTag("first-run-hide")) {
                    Text("HIDE", color = CubePalette.muted, fontSize = 12.sp, letterSpacing = 1.sp)
                }
                if (action.isNotEmpty()) {
                    PrimaryButton(action, onAction, modifier = Modifier.testTag("first-run-action"))
                }
            }
        }
    }
}

private val PANEL_WIDTH = 360.dp
