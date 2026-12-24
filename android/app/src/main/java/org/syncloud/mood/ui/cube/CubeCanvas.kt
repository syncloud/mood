package org.syncloud.mood.ui.cube

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.syncloud.mood.cube.Carousel
import org.syncloud.mood.cube.CubeFrame
import org.syncloud.mood.cube.CubeFrameSource
import org.syncloud.mood.cube.CubeGesture
import org.syncloud.mood.cube.CubeLayout
import org.syncloud.mood.cube.DragAxis
import org.syncloud.mood.cube.FaceAxes
import org.syncloud.mood.cube.FaceRipple
import org.syncloud.mood.cube.FaceSurface
import org.syncloud.mood.cube.FaceSurfaces
import org.syncloud.mood.cube.FaceTap
import org.syncloud.mood.cube.LabelLayout
import org.syncloud.mood.cube.PlatePoint
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.gl.CubeGlView
import org.syncloud.mood.gl.GlRequester
import org.syncloud.mood.ui.CubeUiState
import org.syncloud.mood.ui.TaggedArea
import kotlin.math.abs
import kotlin.math.min

@Composable
fun CubeCanvas(
    cube: CubeUiState,
    carousel: Carousel,
    face: FaceAxes,
    layout: CubeLayout,
    onTurn: (FaceAxes) -> Unit,
    onPick: (FaceAxes, PlatePoint) -> Unit,
    onPreview: (FaceAxes?) -> Unit,
    log: EngineLog,
    modifier: Modifier = Modifier,
) {
    val source = remember { CubeFrameSource() }
    val requester = remember { GlRequester() }
    val density = LocalDensity.current
    val labelTextPx = with(density) { LabelLayout.TEXT_SP.sp.toPx() }
    val dpPx = density.density
    val scope = rememberCoroutineScope()
    val latestCarousel by rememberUpdatedState(carousel)
    val latestTurn by rememberUpdatedState(onTurn)
    val latestPick by rememberUpdatedState(onPick)
    val latestPreview by rememberUpdatedState(onPreview)
    val latestLayout by rememberUpdatedState(layout)
    val latestCube by rememberUpdatedState(cube)
    var preview by remember { mutableStateOf<FaceAxes?>(null) }
    var shownFace by remember { mutableStateOf(face) }
    var axis by remember { mutableStateOf(DragAxis.NONE) }
    var angle by remember { mutableFloatStateOf(0f) }
    var snapping by remember { mutableStateOf(false) }
    var ripple by remember { mutableStateOf<Ripple?>(null) }

    LaunchedEffect(face) {
        if (!snapping && axis == DragAxis.NONE) shownFace = face
    }

    LaunchedEffect(source, requester) {
        var lastGl = 0L
        var surfacesFace: FaceAxes? = null
        var surfacesCarousel: Carousel? = null
        var surfaces = emptyList<FaceSurface>()
        while (true) {
            withFrameNanos {
                val now = System.nanoTime()
                val moving = axis != DragAxis.NONE || snapping
                val active = ripple?.takeIf { now - it.startNanos < RIPPLE_NANOS }
                if (surfacesFace != shownFace || surfacesCarousel !== latestCarousel) {
                    surfacesFace = shownFace
                    surfacesCarousel = latestCarousel
                    surfaces = FaceSurfaces.of(latestCarousel, shownFace)
                }
                val state = latestCube
                source.publish(
                    CubeFrame(
                        layout = latestLayout,
                        axis = axis,
                        angle = angle,
                        surfaces = surfaces,
                        textPx = labelTextPx,
                        dpPx = dpPx,
                        choice = state.choice,
                        ripple = active?.let { FaceRipple(it.face, it.point, (now - it.startNanos) / NANOS) },
                        loading = state.loading,
                    )
                )
                if (moving || active != null || now - lastGl >= IDLE_FRAME_NANOS) {
                    requester.request()
                    lastGl = now
                }
            }
        }
    }

    fun showPreview(next: FaceAxes?) {
        if (next != preview) {
            preview = next
            latestPreview(next)
        }
    }

    fun settle(step: Int) {
        val locked = axis
        if (locked == DragAxis.NONE) {
            angle = 0f
            return
        }
        snapping = true
        scope.launch {
            showPreview(if (step == 0) null else latestCarousel.turn(shownFace, locked, step))
            animate(angle, step * CubeGesture.QUARTER_TURN, animationSpec = spring(dampingRatio = SNAP_DAMPING, stiffness = SNAP_STIFFNESS)) { value, _ ->
                angle = value
            }
            val landed = latestCarousel.turn(shownFace, locked, step)
            shownFace = landed
            axis = DragAxis.NONE
            angle = 0f
            snapping = false
            showPreview(null)
            latestTurn(landed)
        }
    }

    Box(modifier) {
        CubeGlView(source, requester, log, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    val gesture = CubeGesture(min(this.size.width, this.size.height) * DRAG_SPAN)
                    val tracker = VelocityTracker()
                    var active = false
                    detectDragGestures(
                        onDragStart = {
                            active = !snapping
                            if (active) {
                                gesture.start()
                                tracker.resetTracking()
                            }
                        },
                        onDrag = { change, amount ->
                            if (active) {
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                gesture.drag(amount.x, amount.y)
                                axis = gesture.axis
                                angle = gesture.angle
                                showPreview(
                                    if (axis == DragAxis.NONE || abs(angle) < PREVIEW_ANGLE) null
                                    else latestCarousel.turn(shownFace, axis, if (angle > 0f) 1 else -1)
                                )
                            }
                        },
                        onDragEnd = {
                            if (active) {
                                active = false
                                val velocity = tracker.calculateVelocity()
                                settle(gesture.release(velocity.x, velocity.y))
                            }
                        },
                        onDragCancel = {
                            if (active) {
                                active = false
                                settle(0)
                            }
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset ->
                            if (!snapping && axis == DragAxis.NONE) {
                                FaceTap(latestLayout).pointAt(offset.x, offset.y)?.let { point ->
                                    ripple = Ripple(shownFace, point, System.nanoTime())
                                    latestPick(shownFace, point)
                                }
                            }
                        },
                    )
                }
        )
        TaggedArea("cube-face", layout.left, layout.top, layout.half * 2f, layout.half * 2f)
    }
}

private const val NANOS = 1_000_000_000f
private const val IDLE_FRAME_NANOS = 41_000_000L
private const val RIPPLE_NANOS = 1_300_000_000L
private const val DRAG_SPAN = 0.6f
private const val SNAP_DAMPING = 0.82f
private const val SNAP_STIFFNESS = 420f
private const val PREVIEW_ANGLE = 0.05f
