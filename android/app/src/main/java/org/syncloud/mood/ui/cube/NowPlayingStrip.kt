package org.syncloud.mood.ui.cube

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.syncloud.mood.R
import org.syncloud.mood.player.PlayerUiState
import org.syncloud.mood.player.SwipeDecision
import kotlin.math.roundToInt

@Composable
fun NowPlayingStrip(
    player: PlayerUiState,
    cover: Bitmap?,
    onLike: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onDislike: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var width by remember { mutableFloatStateOf(0f) }
    val latestPlayer by rememberUpdatedState(player)
    val latestDislike by rememberUpdatedState(onDislike)
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(PROGRESS_TICK_MILLIS)
        }
    }
    val progress = if (player.durationMs > 0) player.positionAt(now).toFloat() / player.durationMs else 0f

    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = CubePalette.surface,
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { width = it.width.toFloat() },
    ) {
        Column(Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            ProgressLine(progress)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .pointerInput(Unit) {
                        val tracker = VelocityTracker()
                        detectHorizontalDragGestures(
                            onDragStart = { tracker.resetTracking() },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                scope.launch { offset.snapTo(SwipeDecision.follow(offset.value, amount, width)) }
                            },
                            onDragEnd = {
                                val velocity = tracker.calculateVelocity().x
                                val dislike = latestPlayer.isTrack && SwipeDecision.dislikes(offset.value, velocity, width)
                                scope.launch {
                                    if (dislike) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestDislike()
                                        offset.animateTo(-width * SLIDE_FRACTION, tween(SLIDE_MILLIS))
                                    }
                                    offset.animateTo(0f, spring(dampingRatio = RETURN_DAMPING, stiffness = RETURN_STIFFNESS))
                                }
                            },
                            onDragCancel = { scope.launch { offset.animateTo(0f, spring()) } },
                        )
                    }
                    .offset { IntOffset(offset.value.roundToInt(), 0) }
                    .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            ) {
                Cover(cover)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        player.name.ifBlank { "Nothing playing" },
                        color = CubePalette.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("now-playing-title"),
                    )
                    if (player.artist.isNotBlank()) {
                        Text(
                            player.artist,
                            color = CubePalette.muted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                val liked = player.liked == true
                IconButton(onClick = onLike, enabled = player.isTrack, modifier = Modifier.testTag("now-playing-like")) {
                    Icon(
                        painterResource(if (liked) R.drawable.ic_favorite_filled else R.drawable.ic_favorite),
                        contentDescription = if (liked) "Remove like" else "Like",
                        tint = if (liked) CubePalette.accent else CubePalette.onSurface.copy(alpha = if (player.isTrack) 0.9f else 0.35f),
                    )
                }
                FilledIconButton(
                    onClick = onTogglePlay,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = CubePalette.accent, contentColor = CubePalette.onAccent),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        painterResource(if (player.paused) R.drawable.ic_play else R.drawable.ic_pause),
                        contentDescription = if (player.paused) "Play" else "Pause",
                    )
                }
                NextButton(
                    enabled = player.isTrack,
                    onNext = onNext,
                    onDislike = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDislike()
                    },
                )
            }
        }
    }
}

@Composable
private fun NextButton(enabled: Boolean, onNext: () -> Unit, onDislike: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val latestNext by rememberUpdatedState(onNext)
    val latestDislike by rememberUpdatedState(onDislike)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .indication(interaction, LocalIndication.current)
            .pointerInput(enabled) {
                if (enabled) {
                    detectTapGestures(
                        onPress = { position ->
                            val press = PressInteraction.Press(position)
                            interaction.emit(press)
                            val released = tryAwaitRelease()
                            interaction.emit(if (released) PressInteraction.Release(press) else PressInteraction.Cancel(press))
                        },
                        onTap = { latestNext() },
                        onLongPress = { latestDislike() },
                    )
                }
            }
            .semantics {
                role = Role.Button
                contentDescription = "Next"
                onClick(label = "Next") {
                    latestNext()
                    true
                }
                onLongClick(label = "Never play this again") {
                    latestDislike()
                    true
                }
            },
    ) {
        Icon(
            painterResource(R.drawable.ic_skip_next),
            contentDescription = null,
            tint = CubePalette.onSurface.copy(alpha = if (enabled) 0.9f else 0.35f),
        )
    }
}

@Composable
private fun Cover(cover: Bitmap?) {
    val shape = RoundedCornerShape(8.dp)
    if (cover != null) {
        Image(
            bitmap = cover.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(COVER_SIZE)
                .clip(shape),
        )
    } else {
        Box(
            Modifier
                .size(COVER_SIZE)
                .clip(shape)
                .background(CubePalette.onSurface.copy(alpha = 0.08f)),
        )
    }
}

@Composable
private fun ProgressLine(progress: Float) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(CubePalette.onSurface.copy(alpha = 0.1f)),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .background(CubePalette.onSurface.copy(alpha = 0.75f)),
        )
    }
}

private const val PROGRESS_TICK_MILLIS = 250L
private const val SLIDE_FRACTION = 0.45f
private const val SLIDE_MILLIS = 140
private const val RETURN_DAMPING = 0.7f
private const val RETURN_STIFFNESS = 500f
private val COVER_SIZE = 44.dp
