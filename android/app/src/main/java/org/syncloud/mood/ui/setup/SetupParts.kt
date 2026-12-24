package org.syncloud.mood.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.syncloud.mood.setup.SetupAdvice
import org.syncloud.mood.setup.SetupStep
import org.syncloud.mood.ui.cube.CubePalette

@Composable
fun StepTitle(text: String) {
    Text(text, color = CubePalette.onSurface, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
fun StepText(text: String) {
    Text(text, color = CubePalette.onSurface.copy(alpha = 0.86f), fontSize = 15.sp, lineHeight = 22.sp)
}

@Composable
fun StepNote(text: String) {
    Text(text, color = CubePalette.muted, fontSize = 13.sp, lineHeight = 19.sp)
}

@Composable
fun StepHeading(text: String) {
    Text(text.uppercase(), color = CubePalette.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp)
}

@Composable
fun StepSuccess(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(10.dp).background(CubePalette.accent, CircleShape))
        Text(text, color = CubePalette.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = CubePalette.accent,
            contentColor = CubePalette.onAccent,
            disabledContainerColor = CubePalette.onSurface.copy(alpha = 0.12f),
            disabledContentColor = CubePalette.onSurface.copy(alpha = 0.38f),
        ),
        modifier = modifier,
    ) {
        Text(text.uppercase(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CubePalette.onSurface),
        modifier = modifier,
    ) {
        Text(text.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(onClick = onClick, enabled = enabled) {
        Text(text.uppercase(), color = if (enabled) CubePalette.muted else CubePalette.muted.copy(alpha = 0.3f), fontSize = 12.sp, letterSpacing = 1.sp)
    }
}

@Composable
fun CopyValue(label: String, value: String, onCopy: (String) -> Unit) {
    Surface(shape = RoundedCornerShape(14.dp), color = CubePalette.surface, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                StepHeading(label)
                Text(value.ifBlank { "unknown" }, color = CubePalette.onSurface, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
            }
            TextButton(onClick = { onCopy(value) }, enabled = value.isNotBlank()) {
                Text("COPY", color = CubePalette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
fun MoreInfo(label: String, content: @Composable () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label.uppercase(), color = CubePalette.muted, fontSize = 12.sp, letterSpacing = 1.sp)
            Text("▾", color = CubePalette.muted, fontSize = 12.sp, modifier = Modifier.rotate(if (open) 180f else 0f))
        }
    }
    if (open) content()
}

@Composable
fun AdviceCard(advice: SetupAdvice, onGo: (SetupStep) -> Unit) {
    Surface(shape = RoundedCornerShape(14.dp), color = WARNING_SURFACE, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(advice.text, color = CubePalette.onSurface, fontSize = 14.sp, lineHeight = 20.sp)
            val step = advice.step
            if (step != null) {
                QuietButton("Go to step ${step.ordinal + 1}", { onGo(step) })
            }
        }
    }
}

@Composable
fun ProgressDots(current: Int, total: Int, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        for (number in 1..total) {
            val color = when {
                number == current -> CubePalette.accent
                number < current -> CubePalette.onSurface.copy(alpha = 0.55f)
                else -> CubePalette.onSurface.copy(alpha = 0.18f)
            }
            Box(Modifier.size(if (number == current) 9.dp else 7.dp).background(color, CircleShape))
        }
    }
}

private val WARNING_SURFACE = Color(0xE02A1A12)
