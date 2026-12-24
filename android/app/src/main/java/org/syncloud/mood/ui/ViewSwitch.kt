package org.syncloud.mood.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.syncloud.mood.settings.MainView
import org.syncloud.mood.ui.cube.CubePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ViewSwitch(current: MainView, onSwitch: (MainView) -> Unit, modifier: Modifier = Modifier) {
    val target = if (current == MainView.CUBE) MainView.CIRCLE else MainView.CUBE
    val color = CubePalette.onSurface
    IconButton(
        onClick = { onSwitch(target) },
        modifier = modifier.semantics {
            contentDescription = if (target == MainView.CIRCLE) "Switch to the circle" else "Switch to the cube"
        },
    ) {
        Canvas(Modifier.size(20.dp)) {
            val stroke = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
            val radius = size.minDimension / 2f - stroke.width
            when (target) {
                MainView.CIRCLE -> {
                    drawCircle(color, radius = radius, style = stroke)
                    drawCircle(color, radius = 2.dp.toPx())
                }
                MainView.CUBE -> {
                    val corners = (0 until 6).map { i ->
                        val angle = (-90.0 + 60.0 * i) * PI / 180.0
                        Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat())
                    }
                    val outline = Path().apply {
                        moveTo(corners[0].x, corners[0].y)
                        corners.drop(1).forEach { lineTo(it.x, it.y) }
                        close()
                    }
                    drawPath(outline, color, style = stroke)
                    listOf(corners[1], corners[3], corners[5]).forEach {
                        drawLine(color, center, it, strokeWidth = stroke.width)
                    }
                }
            }
        }
    }
}
