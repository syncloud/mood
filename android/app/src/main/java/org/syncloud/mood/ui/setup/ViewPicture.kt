package org.syncloud.mood.ui.setup

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import org.syncloud.mood.settings.MainView
import org.syncloud.mood.ui.cube.CubePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ViewPicture(view: MainView, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        when (view) {
            MainView.CUBE -> drawCubePicture()
            MainView.CIRCLE -> drawCirclePicture()
        }
    }
}

private fun DrawScope.drawCubePicture() {
    val span = size.minDimension
    val side = span * 0.64f
    val depth = span * 0.2f
    val left = (size.width - side - depth) / 2f
    val top = (size.height - side - depth) / 2f + depth
    val right = left + side
    val bottom = top + side
    val edge = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
    val lid = Path().apply {
        moveTo(left, top)
        lineTo(left + depth, top - depth)
        lineTo(right + depth, top - depth)
        lineTo(right, top)
        close()
    }
    val flank = Path().apply {
        moveTo(right, top)
        lineTo(right + depth, top - depth)
        lineTo(right + depth, bottom - depth)
        lineTo(right, bottom)
        close()
    }
    drawPath(lid, CubePalette.onSurface.copy(alpha = 0.10f))
    drawPath(flank, CubePalette.onSurface.copy(alpha = 0.05f))
    drawPath(lid, FAINT_EDGE, style = edge)
    drawPath(flank, FAINT_EDGE, style = edge)
    drawRect(CubePalette.accent.copy(alpha = 0.14f), Offset(left, top), Size(side, side))
    drawRect(EDGE, Offset(left, top), Size(side, side), style = edge)

    val inset = side * 0.13f
    val half = side * 0.15f
    val midX = left + side / 2f
    val midY = top + side / 2f
    val word = 2.dp.toPx()
    drawLine(WORD, Offset(midX - half, top + inset), Offset(midX + half, top + inset), word, StrokeCap.Round)
    drawLine(WORD, Offset(midX - half, bottom - inset), Offset(midX + half, bottom - inset), word, StrokeCap.Round)
    drawLine(WORD, Offset(left + inset, midY - half), Offset(left + inset, midY + half), word, StrokeCap.Round)
    drawLine(WORD, Offset(right - inset, midY - half), Offset(right - inset, midY + half), word, StrokeCap.Round)

    val spot = Offset(left + side * 0.66f, top + side * 0.36f)
    val ring = side * 0.14f
    drawCircle(
        Brush.radialGradient(listOf(CubePalette.accent.copy(alpha = 0.5f), Color.Transparent), center = spot, radius = ring * 1.4f),
        radius = ring * 1.4f,
        center = spot,
    )
    drawCircle(CubePalette.lit.copy(alpha = 0.7f), radius = ring, center = spot, style = Stroke(width = 1.dp.toPx()))
    drawCircle(CubePalette.lit, radius = 3.dp.toPx(), center = spot)
    drawCircle(Color.White, radius = 1.2.dp.toPx(), center = spot)
}

private fun DrawScope.drawCirclePicture() {
    val span = size.minDimension
    val radius = span * 0.42f
    val hub = span * 0.12f
    val thin = 1.dp.toPx()
    val words = (0 until WORDS).map { k ->
        val angle = -PI / 2 + 2 * PI * k / WORDS
        Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat())
    }
    drawCircle(CubePalette.onSurface.copy(alpha = 0.14f), radius = radius, center = center, style = Stroke(width = thin))
    drawCircle(CubePalette.onSurface.copy(alpha = 0.06f), radius = hub, center = center)
    drawCircle(CubePalette.onSurface.copy(alpha = 0.3f), radius = hub, center = center, style = Stroke(width = thin))

    val trace = Path().apply {
        TRACE.forEachIndexed { i, k -> if (i == 0) moveTo(words[k].x, words[k].y) else lineTo(words[k].x, words[k].y) }
        lineTo(center.x, center.y)
    }
    drawPath(trace, CubePalette.accent.copy(alpha = 0.3f), style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(trace, CubePalette.lit.copy(alpha = 0.95f), style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

    val sweep = hub + 3.dp.toPx()
    drawArc(
        CubePalette.lit,
        startAngle = -90f,
        sweepAngle = 250f,
        useCenter = false,
        topLeft = Offset(center.x - sweep, center.y - sweep),
        size = Size(sweep * 2f, sweep * 2f),
        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
    )

    words.forEachIndexed { k, point ->
        if (k in TRACE) {
            drawCircle(CubePalette.accent.copy(alpha = 0.35f), radius = 4.5.dp.toPx(), center = point)
            drawCircle(CubePalette.lit, radius = 2.5.dp.toPx(), center = point)
        } else {
            drawCircle(CubePalette.onSurface.copy(alpha = 0.55f), radius = 1.8.dp.toPx(), center = point)
        }
    }
}

private const val WORDS = 14
private val TRACE = listOf(11, 1, 3)
private val EDGE = CubePalette.onSurface.copy(alpha = 0.7f)
private val FAINT_EDGE = CubePalette.onSurface.copy(alpha = 0.35f)
private val WORD = CubePalette.onSurface.copy(alpha = 0.45f)
