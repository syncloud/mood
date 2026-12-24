package org.syncloud.mood.ui.cube

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.syncloud.mood.cube.CubeMap
import org.syncloud.mood.cube.CubeMapLayout
import org.syncloud.mood.cube.FaceAxes
import org.syncloud.mood.cube.FaceChoice
import org.syncloud.mood.cube.MapPoint
import org.syncloud.mood.cube.MapRect
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CubeMapView(
    map: CubeMap,
    geometry: CubeMapLayout,
    face: FaceAxes,
    preview: FaceAxes?,
    choice: FaceChoice?,
    textMeasurer: TextMeasurer,
    headerStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    val start = map.cell(face)
    val column = remember(map) { Animatable(start.column.toFloat()) }
    val row = remember(map) { Animatable(start.row.toFloat()) }
    var last by remember(map) { mutableStateOf(face) }
    val appear = remember { Animatable(if (choice != null) 1f else 0f) }

    LaunchedEffect(choice) {
        if (choice == null) {
            appear.snapTo(0f)
        } else {
            appear.snapTo(0f)
            appear.animateTo(1f, spring(dampingRatio = APPEAR_DAMPING, stiffness = APPEAR_STIFFNESS))
        }
    }

    LaunchedEffect(face, map) {
        val target = map.cell(face)
        val from = map.cell(last)
        val motion = map.motion(last, face)
        last = face
        if (target.column < 0 || target.row < 0) return@LaunchedEffect
        launch { glide(column, from.column, motion.columns, target.column, map.size) }
        launch { glide(row, from.row, motion.rows, target.row, map.size) }
    }

    Canvas(modifier) {
        val n = map.size
        val currentColumn = wrap(column.value, n)
        val currentRow = wrap(row.value, n)
        for (c in 0 until n) {
            val emphasis = 1f - abs(currentColumn - c).coerceAtMost(1f)
            drawColumnHeader(textMeasurer, headerStyle, map.headers[c], geometry.columnHeader(c), emphasis)
        }
        for (r in 0 until n) {
            val emphasis = 1f - abs(currentRow - r).coerceAtMost(1f)
            drawRowHeader(textMeasurer, headerStyle, map.headers[r], geometry.rowHeader(r), emphasis)
        }
        val radius = CornerRadius(geometry.cell * 0.28f, geometry.cell * 0.28f)
        for (c in 0 until n) {
            for (r in 0 until n) {
                if (c != r) {
                    val rect = geometry.cell(c.toFloat(), r.toFloat())
                    drawRoundRect(CELL, Offset(rect.left, rect.top), Size(rect.width, rect.height), radius)
                }
            }
        }
        preview?.let { target ->
            val cell = map.cell(target)
            if (cell.column >= 0 && cell.row >= 0) {
                val rect = geometry.cell(cell.column.toFloat(), cell.row.toFloat())
                drawRoundRect(
                    CubePalette.lit.copy(alpha = 0.55f),
                    Offset(rect.left, rect.top),
                    Size(rect.width, rect.height),
                    radius,
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }
        }
        val gridRight = geometry.gridLeft + geometry.grid
        val gridBottom = geometry.gridTop + geometry.grid
        clipRect(geometry.gridLeft, geometry.gridTop, gridRight, gridBottom) {
            listOf(-n, 0, n).forEach { dc ->
                listOf(-n, 0, n).forEach { dr ->
                    val rect = geometry.cell(column.value + dc, row.value + dr)
                    if (rect.right > geometry.gridLeft && rect.left < gridRight && rect.bottom > geometry.gridTop && rect.top < gridBottom) {
                        drawHighlight(rect, radius)
                    }
                }
            }
        }
        choice?.let { chosen ->
            val cell = map.cell(chosen.face)
            if (cell.column >= 0 && cell.row >= 0) drawSelection(geometry.marker(cell.column, cell.row, chosen.point), appear.value)
        }
    }
}

private suspend fun glide(value: Animatable<Float, *>, from: Int, steps: Int, target: Int, size: Int) {
    if (steps == 0 || from < 0) {
        value.snapTo(target.toFloat())
        return
    }
    val shift = ((from - value.value) / size).roundToInt() * size
    value.snapTo(value.value + shift)
    value.animateTo((from + steps).toFloat(), tween(GLIDE_MILLIS, easing = FastOutSlowInEasing))
    value.snapTo(target.toFloat())
}

private fun wrap(value: Float, size: Int): Float = ((value % size) + size) % size

private fun DrawScope.drawHighlight(rect: MapRect, radius: CornerRadius) {
    val centre = Offset(rect.centreX, rect.centreY)
    val glow = rect.width * 1.1f
    drawCircle(
        Brush.radialGradient(listOf(CubePalette.accent.copy(alpha = 0.45f), Color.Transparent), center = centre, radius = glow),
        radius = glow,
        center = centre,
    )
    drawRoundRect(CubePalette.lit, Offset(rect.left, rect.top), Size(rect.width, rect.height), radius)
}

private fun DrawScope.drawSelection(point: MapPoint, appear: Float) {
    if (appear <= 0f) return
    val centre = Offset(point.x, point.y)
    drawCircle(CubePalette.lit.copy(alpha = 0.55f * appear.coerceAtMost(1f)), radius = 5.dp.toPx() * appear, center = centre, style = Stroke(width = 1.dp.toPx()))
    drawCircle(SELECTION_EDGE, radius = 2.9.dp.toPx() * appear, center = centre)
    drawCircle(Color.White, radius = 2.dp.toPx() * appear, center = centre)
}

private fun DrawScope.drawColumnHeader(textMeasurer: TextMeasurer, style: TextStyle, text: String, rect: MapRect, emphasis: Float) {
    val measured = textMeasurer.measure(text, style.copy(color = headerColour(emphasis)))
    val pivot = Offset(rect.centreX, rect.bottom - measured.size.width / 2f)
    rotate(-90f, pivot = pivot) {
        drawText(measured, topLeft = Offset(pivot.x - measured.size.width / 2f, pivot.y - measured.size.height / 2f))
    }
}

private fun DrawScope.drawRowHeader(textMeasurer: TextMeasurer, style: TextStyle, text: String, rect: MapRect, emphasis: Float) {
    val measured = textMeasurer.measure(text, style.copy(color = headerColour(emphasis)))
    drawText(measured, topLeft = Offset(rect.right - measured.size.width, rect.centreY - measured.size.height / 2f))
}

private fun headerColour(emphasis: Float): Color =
    lerp(CubePalette.muted.copy(alpha = 0.45f), CubePalette.lit, emphasis.coerceIn(0f, 1f))

private const val GLIDE_MILLIS = 420
private const val APPEAR_DAMPING = 0.5f
private const val APPEAR_STIFFNESS = 380f
private val SELECTION_EDGE = Color(0xCC0A0C1B)
private val CELL = Color(0x1FBFE6F2)
