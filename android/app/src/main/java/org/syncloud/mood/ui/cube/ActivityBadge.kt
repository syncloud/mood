package org.syncloud.mood.ui.cube

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.syncloud.mood.progress.ProgressBadge

@Composable
fun ActivityBadge(badge: ProgressBadge, modifier: Modifier = Modifier) {
    val ring = CubePalette.onSurface.copy(alpha = 0.75f)
    val track = CubePalette.onSurface.copy(alpha = 0.14f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = "Updating: ${badge.label}" },
    ) {
        val fraction = badge.fraction
        if (fraction != null) {
            CircularProgressIndicator(
                progress = { fraction },
                color = ring,
                trackColor = track,
                strokeWidth = RING_STROKE,
                modifier = Modifier.size(RING_SIZE),
            )
        } else {
            CircularProgressIndicator(
                color = ring,
                trackColor = track,
                strokeWidth = RING_STROKE,
                modifier = Modifier.size(RING_SIZE),
            )
        }
        Text(
            badge.label,
            color = CubePalette.muted,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            letterSpacing = 0.3.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val RING_SIZE = 18.dp
private val RING_STROKE = 1.5.dp
