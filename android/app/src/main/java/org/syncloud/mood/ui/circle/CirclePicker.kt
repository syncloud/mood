package org.syncloud.mood.ui.circle

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.syncloud.mood.engine.cube.Dimension
import org.syncloud.mood.circle.CircleAction
import org.syncloud.mood.circle.CircleController
import org.syncloud.mood.circle.CircleHits
import org.syncloud.mood.circle.CircleLayout
import org.syncloud.mood.circle.CircleNode
import org.syncloud.mood.circle.CircleNodes
import org.syncloud.mood.circle.CirclePath
import org.syncloud.mood.circle.CirclePillStyle
import org.syncloud.mood.circle.CirclePoint
import org.syncloud.mood.circle.CircleZone
import org.syncloud.mood.circle.Fisheye
import org.syncloud.mood.cube.CubeFrameSource
import org.syncloud.mood.cube.LabelLayout
import org.syncloud.mood.cube.PillStyle
import org.syncloud.mood.cube.TextExtent
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.gl.CubeGlView
import org.syncloud.mood.gl.GlRequester
import org.syncloud.mood.ui.cube.CubePalette
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

@Composable
fun CirclePicker(
    dimensions: List<Dimension>,
    areaLeft: Float,
    areaTop: Float,
    areaRight: Float,
    areaBottom: Float,
    loading: Boolean,
    selection: CirclePath,
    onSelection: (CirclePath) -> Unit,
    onPlay: (CirclePath) -> Unit,
    onHolding: (Boolean) -> Unit,
    log: EngineLog,
    modifier: Modifier = Modifier,
) {
    val source = remember { CubeFrameSource() }
    val requester = remember { GlRequester() }
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val textMeasurer = rememberTextMeasurer()
    val textPx = with(density) { CirclePillStyle.TEXT_SP.sp.toPx() }
    val pillStyle = TextStyle(fontSize = CirclePillStyle.TEXT_SP.sp, fontWeight = FontWeight.Medium, letterSpacing = LabelLayout.LETTER_SPACING_EM.em)
    val nodes = remember(dimensions) { CircleNodes.of(dimensions) }
    val fisheye = remember { Fisheye() }
    var layout by remember { mutableStateOf<CircleLayout?>(null) }
    LaunchedEffect(nodes, areaLeft, areaTop, areaRight, areaBottom, density) {
        if (areaRight <= areaLeft || areaBottom <= areaTop) return@LaunchedEffect
        val extents = nodes.associate { node ->
            val measured = textMeasurer.measure(node.label, pillStyle)
            node.label to TextExtent(measured.size.width.toFloat(), measured.size.height.toFloat(), measured.firstBaseline)
        }
        val style = with(density) { CirclePillStyle.of(textPx, LABEL_GAP.toPx()) }
        val clearance = with(density) { DOT_CLEARANCE.toPx() }
        val spacing = with(density) { PILL_SPACING.toPx() }
        layout = withContext(Dispatchers.Default) {
            CircleLayout.fit(nodes, areaLeft, areaTop, areaRight, areaBottom, style, clearance, spacing, { extents.getValue(it) }, fisheye)
        }
    }
    val hits = remember(density) { CircleHits(with(density) { HIT_RADIUS.toPx() }) }
    val slop = with(density) { TAP_SLOP.toPx() }
    val controller = remember(slop) { CircleController(selection, slop) }
    val latestLayout by rememberUpdatedState(layout)
    val latestSelection by rememberUpdatedState(onSelection)
    val latestPlay by rememberUpdatedState(onPlay)
    val latestHolding by rememberUpdatedState(onHolding)
    val latestLoading by rememberUpdatedState(loading)
    var fading by remember { mutableStateOf<CirclePath?>(null) }
    var fadeStart by remember { mutableLongStateOf(0L) }
    var flashStart by remember { mutableLongStateOf(0L) }
    var finger by remember { mutableStateOf<CirclePoint?>(null) }
    var stroking by remember { mutableStateOf(false) }
    var added by remember { mutableStateOf(emptyMap<Int, Long>()) }
    var frameNanos by remember { mutableLongStateOf(System.nanoTime()) }
    var fingerAngle by remember { mutableFloatStateOf(0f) }
    var reach by remember { mutableFloatStateOf(0f) }
    var released by remember { mutableFloatStateOf(0f) }
    var releaseStart by remember { mutableLongStateOf(0L) }

    LaunchedEffect(selection) {
        if (controller.stroke == null) controller.selection = selection
    }

    fun spread(now: Long): Float {
        if (finger != null) return reach
        val t = (now - releaseStart).toFloat() / GLIDE_NANOS
        if (t >= 1f) return 0f
        val eased = 1f - (1f - t) * (1f - t)
        return released * (1f - eased)
    }

    fun warpedAt(now: Long): CircleLayout? = latestLayout?.let { base ->
        val strength = spread(now)
        if (strength > 0f) base.warped(fisheye, fingerAngle, strength) else base
    }

    fun play(path: CirclePath, now: Long) {
        flashStart = now
        confirmHaptic(view)
        latestPlay(path)
    }

    LaunchedEffect(requester) {
        var lastGl = 0L
        var lastDraw = 0L
        var wasHolding = false
        while (true) {
            withFrameNanos {
                val now = System.nanoTime()
                if (now - lastGl >= IDLE_FRAME_NANOS) {
                    requester.request()
                    lastGl = now
                }
                val holding = controller.holding
                if (holding != wasHolding) {
                    wasHolding = holding
                    latestHolding(holding)
                }
                val busy = finger != null ||
                    latestLoading ||
                    now - releaseStart < GLIDE_NANOS ||
                    now - fadeStart < FADE_NANOS ||
                    now - flashStart < FLASH_NANOS ||
                    added.values.any { now - it < POP_NANOS }
                if (busy || now - lastDraw >= IDLE_FRAME_NANOS) {
                    frameNanos = now
                    lastDraw = now
                }
            }
        }
    }

    Box(modifier) {
        CubeGlView(source, requester, log, Modifier.fillMaxSize())
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(hits, controller) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val base = latestLayout ?: return@awaitEachGesture
                        val start = down.position
                        fingerAngle = base.fingerAngle(start.x, start.y)
                        reach = fisheye.strength(base.rho(start.x, start.y), CircleLayout.CENTRE_FRACTION)
                        finger = CirclePoint(start.x, start.y)
                        val first = warpedAt(System.nanoTime()) ?: base
                        val zone = zoneOf(first, start.x, start.y)
                        val node = hits.at(first, start.x, start.y, reach = hits.radius * START_REACH) ?: hits.pillAt(first, start.x, start.y)
                        down.consume()
                        controller.down(node, zone, start.x, start.y)
                        var last = CirclePoint(start.x, start.y)
                        while (true) {
                            val event = withTimeoutOrNull(TICK_MILLIS) { awaitPointerEvent() }
                            val now = System.nanoTime()
                            if (event != null) {
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                val point = CirclePoint(change.position.x, change.position.y)
                                fingerAngle = base.fingerAngle(point.x, point.y)
                                reach = fisheye.strength(base.rho(point.x, point.y), CircleLayout.CENTRE_FRACTION)
                                val warped = warpedAt(now) ?: base
                                val here = zoneOf(warped, point.x, point.y)
                                val crossed = if (here == CircleZone.CENTRE) emptyList() else hits.crossed(warped, last, point)
                                val wasStroking = controller.stroke != null
                                val newly = controller.move(point.x, point.y, crossed, here, now)
                                if (!wasStroking && controller.stroke != null) {
                                    fading = controller.selection.takeIf { !it.isEmpty && controller.shown != it }
                                    fadeStart = now
                                    stroking = true
                                }
                                newly.forEach { n ->
                                    added = added + (n.index to now)
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                last = point
                                finger = point
                                change.consume()
                            }
                            controller.tick(now)?.let { path ->
                                latestSelection(path)
                                play(path, now)
                            }
                        }
                        val now = System.nanoTime()
                        val endZone = latestLayout?.let { zoneOf(warpedAt(now) ?: it, last.x, last.y) } ?: CircleZone.RING
                        released = spread(now)
                        releaseStart = now
                        finger = null
                        stroking = false
                        val outcome = controller.up(endZone)
                        when (outcome.action) {
                            CircleAction.SELECTED -> {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestSelection(outcome.path)
                            }
                            CircleAction.PLAY -> play(outcome.path, now)
                            CircleAction.CLEARED, CircleAction.CANCELLED -> {
                                fading = outcome.path
                                fadeStart = now
                                latestSelection(controller.selection)
                            }
                            CircleAction.NONE -> Unit
                        }
                    }
                }
        ) {
            val now = frameNanos
            val current = warpedAt(now) ?: return@Canvas
            val centre = Offset(current.centreX, current.centreY)
            drawOval(
                GUIDE,
                topLeft = Offset(current.centreX - current.radiusX, current.centreY - current.radiusY),
                size = Size(current.radiusX * 2f, current.radiusY * 2f),
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(CENTRE_FILL, radius = current.centreRadius, center = centre)
            drawCircle(CENTRE_RING, radius = current.centreRadius, center = centre, style = Stroke(width = 1.dp.toPx()))

            val stroke = controller.stroke
            val shown = controller.shown
            val progress = stroke?.progress(now) ?: 0f
            val fadingAlpha = fading?.let { (1f - (now - fadeStart).toFloat() / FADE_NANOS).coerceIn(0f, 1f) } ?: 0f
            fading?.let { old -> if (fadingAlpha > 0f) drawTrace(current, old, null, fadingAlpha, 0f) }
            drawTrace(current, shown, finger.takeIf { stroking && stroke?.fired != true }, 1f, progress)
            if (stroke != null && progress > 0f) {
                drawCountdown(current, progress, now)
            } else if (!shown.isEmpty && !stroking) {
                drawPlayLabel(textMeasurer, centre, if (latestLoading) 0.35f else 0.75f)
            }
            val flash = (now - flashStart).toFloat() / FLASH_NANOS
            if (flashStart > 0L && flash in 0f..1f) drawFlash(centre, current.centreRadius, flash)

            nodes.forEach { node ->
                val chosen = shown.contains(node)
                val glow = if (chosen) 1f else if (fading?.contains(node) == true) fadingAlpha else 0f
                val presence = if (shown.blocked(node)) BLOCKED_ALPHA else 1f
                val pop = added[node.index]?.takeIf { chosen }?.let { exp(-(now - it) / 1_000_000_000f * POP_DECAY) } ?: 0f
                drawNode(current.point(node), glow, presence, pop, loading && chosen, now)
                drawPill(textMeasurer, pillStyle, textPx, current, node, glow, presence)
            }
        }
    }
}

private fun zoneOf(layout: CircleLayout, x: Float, y: Float): CircleZone = when {
    layout.inCentre(x, y) -> CircleZone.CENTRE
    layout.rho(x, y) > OUTSIDE_RHO -> CircleZone.OUTSIDE
    else -> CircleZone.RING
}

private fun DrawScope.drawPlayLabel(textMeasurer: TextMeasurer, centre: Offset, alpha: Float) {
    val measured = textMeasurer.measure(
        "PLAY",
        TextStyle(color = CubePalette.lit.copy(alpha = alpha), fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.3.em),
    )
    drawText(measured, topLeft = Offset(centre.x - measured.size.width / 2f, centre.y - measured.size.height / 2f))
}

private fun confirmHaptic(view: View) {
    val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS
    view.performHapticFeedback(constant)
}

private fun DrawScope.drawTrace(layout: CircleLayout, path: CirclePath, finger: CirclePoint?, alpha: Float, progress: Float) {
    if (path.isEmpty) return
    val line = Path()
    path.nodes.forEachIndexed { k, node ->
        val p = layout.point(node)
        if (k == 0) line.moveTo(p.x, p.y) else line.lineTo(p.x, p.y)
    }
    finger?.let { line.lineTo(it.x, it.y) }
    drawPath(
        line,
        CubePalette.accent.copy(alpha = (0.22f + 0.38f * progress) * alpha),
        style = Stroke(width = (10f + 6f * progress).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        line,
        lerp(CubePalette.lit, Color.White, 0.6f * progress).copy(alpha = 0.95f * alpha),
        style = Stroke(width = (2.5f + 1.5f * progress).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawCountdown(layout: CircleLayout, progress: Float, now: Long) {
    val centre = Offset(layout.centreX, layout.centreY)
    val radius = layout.centreRadius
    drawSweep(Offset(layout.centreX - layout.radiusX, layout.centreY - layout.radiusY), Size(layout.radiusX * 2f, layout.radiusY * 2f), progress)
    val pulse = 0.5f + 0.5f * sin(now / 1_000_000_000f * 2f * PI.toFloat() * 1.5f)
    val ring = radius + (3f + 2f * pulse).dp.toPx()
    val topLeft = Offset(centre.x - ring, centre.y - ring)
    val size = Size(ring * 2f, ring * 2f)
    drawCircle(
        Brush.radialGradient(listOf(CubePalette.accent.copy(alpha = 0.18f * progress + 0.06f * pulse), Color.Transparent), center = centre, radius = radius * 1.2f),
        radius = radius * 1.2f,
        center = centre,
    )
    drawSweep(topLeft, size, progress)
}

private fun DrawScope.drawSweep(topLeft: Offset, size: Size, progress: Float) {
    drawArc(
        CubePalette.accent.copy(alpha = 0.3f),
        startAngle = -90f,
        sweepAngle = 360f * progress,
        useCenter = false,
        topLeft = topLeft,
        size = size,
        style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round),
    )
    drawArc(
        CubePalette.lit,
        startAngle = -90f,
        sweepAngle = 360f * progress,
        useCenter = false,
        topLeft = topLeft,
        size = size,
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawFlash(centre: Offset, radius: Float, phase: Float) {
    val reach = radius * (1f + 2.5f * phase)
    drawCircle(
        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.7f * (1f - phase)), CubePalette.accent.copy(alpha = 0.25f * (1f - phase)), Color.Transparent), center = centre, radius = reach),
        radius = reach,
        center = centre,
    )
}

private fun DrawScope.drawNode(point: CirclePoint, glow: Float, presence: Float, pop: Float, loading: Boolean, now: Long) {
    val centre = Offset(point.x, point.y)
    if (glow > 0f) {
        val breath = if (loading) 0.5f + 0.5f * sin(now / 1_000_000_000f * 7f) else 0f
        val reach = (22f * (1f + 0.5f * pop) + 6f * breath).dp.toPx()
        drawCircle(
            Brush.radialGradient(listOf(CubePalette.accent.copy(alpha = 0.55f * glow), Color.Transparent), center = centre, radius = reach),
            radius = reach,
            center = centre,
        )
        drawCircle(CubePalette.lit.copy(alpha = glow), radius = 6.dp.toPx() * (1f + 0.6f * pop), center = centre)
        drawCircle(Color.White.copy(alpha = glow), radius = 2.5.dp.toPx(), center = centre)
    }
    if (glow < 1f) {
        val idle = (1f - glow) * presence
        drawCircle(CubePalette.onSurface.copy(alpha = 0.55f * idle), radius = 4.dp.toPx(), center = centre)
        drawCircle(CubePalette.onSurface.copy(alpha = 0.22f * idle), radius = 9.dp.toPx(), center = centre, style = Stroke(width = 1.dp.toPx()))
    }
}

private fun DrawScope.drawPill(
    textMeasurer: TextMeasurer,
    style: TextStyle,
    textPx: Float,
    layout: CircleLayout,
    node: CircleNode,
    glow: Float,
    presence: Float,
) {
    val pill = layout.pill(node)
    val stroke = (textPx * PillStyle.OUTLINE_EM).coerceAtLeast(1f)
    val inset = stroke / 2f
    val size = Size(pill.width - stroke, pill.height - stroke)
    val radius = CornerRadius(size.height / 2f, size.height / 2f)
    val left = pill.centreX - pill.width / 2f
    val top = pill.centreY - pill.height / 2f
    val fill = Color(PillStyle.FILL_COLOUR)
    val outline = lerp(Color(PillStyle.OUTLINE_COLOUR), CubePalette.lit, glow)
    val text = lerp(Color(PillStyle.TEXT_COLOUR), Color.White, glow)
    val measured = textMeasurer.measure(pill.text, style.copy(color = text.copy(alpha = text.alpha * presence)))
    rotate(-Math.toDegrees(layout.tilt.toDouble()).toFloat(), pivot = Offset(pill.centreX, pill.centreY)) {
        drawRoundRect(fill.copy(alpha = fill.alpha * presence + 0.12f * glow), Offset(left + inset, top + inset), size, radius)
        drawRoundRect(outline.copy(alpha = outline.alpha * presence), Offset(left + inset, top + inset), size, radius, style = Stroke(width = stroke))
        scale(pill.scale, pivot = Offset(left + pill.padX, top + pill.padY)) {
            drawText(measured, topLeft = Offset(left + pill.padX, top + pill.padY))
        }
    }
}

private const val IDLE_FRAME_NANOS = 41_000_000L
private const val FADE_NANOS = 300_000_000L
private const val FLASH_NANOS = 350_000_000L
private const val POP_NANOS = 450_000_000L
private const val POP_DECAY = 7f
private const val TICK_MILLIS = 16L
private const val START_REACH = 1.5f
private const val OUTSIDE_RHO = 1.15f
private const val GLIDE_NANOS = 250_000_000L
private const val BLOCKED_ALPHA = 0.22f
private val HIT_RADIUS = 28.dp
private val TAP_SLOP = 10.dp
private val LABEL_GAP = 12.dp
private val DOT_CLEARANCE = 11.dp
private val PILL_SPACING = 3.dp
private val GUIDE = Color(0x0DFFFFFF)
private val CENTRE_FILL = Color(0x0AFFFFFF)
private val CENTRE_RING = Color(0x26FFFFFF)
