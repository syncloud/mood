package org.syncloud.mood.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.syncloud.mood.progress.ProgressStage
import org.syncloud.mood.ui.cube.CubePalette

@Composable
fun StageProgress(stage: ProgressStage, modifier: Modifier = Modifier) {
    val track = CubePalette.onSurface.copy(alpha = 0.14f)
    val bar = Modifier.fillMaxWidth().height(BAR_HEIGHT).testTag("stage-progress-bar")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier.fillMaxWidth()) {
        Text(stage.title, color = CubePalette.onSurface, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
        val fraction = stage.fraction
        if (fraction != null) {
            LinearProgressIndicator(
                progress = { fraction },
                color = CubePalette.accent,
                trackColor = track,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
                modifier = bar,
            )
        } else {
            LinearProgressIndicator(
                color = CubePalette.accent,
                trackColor = track,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                modifier = bar,
            )
        }
        if (stage.counted) {
            Text(stage.count, color = CubePalette.muted, fontSize = 12.sp, letterSpacing = 0.3.sp, modifier = Modifier.testTag("stage-progress-count"))
        }
    }
}

private val BAR_HEIGHT = 4.dp
