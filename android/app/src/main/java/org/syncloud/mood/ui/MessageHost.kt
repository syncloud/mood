package org.syncloud.mood.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.syncloud.mood.ui.cube.CubePalette

@Composable
fun MessageHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CubePalette.panel,
                border = BorderStroke(1.dp, CubePalette.onSurface.copy(alpha = 0.1f)),
                modifier = Modifier.widthIn(max = MESSAGE_WIDTH).testTag("message-bar"),
            ) {
                Text(
                    data.visuals.message,
                    color = CubePalette.onSurface,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    letterSpacing = 0.2.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                )
            }
        }
    }
}

private val MESSAGE_WIDTH = 480.dp
