package org.syncloud.mood.ui.cube

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

@Composable
fun StatusLine(text: String, hint: Boolean, modifier: Modifier = Modifier) {
    Text(
        text,
        color = if (hint) CubePalette.muted else CubePalette.onSurface,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        fontWeight = if (hint) FontWeight.Normal else FontWeight.Medium,
        letterSpacing = 0.4.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}
