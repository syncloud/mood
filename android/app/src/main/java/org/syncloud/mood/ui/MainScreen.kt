package org.syncloud.mood.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.syncloud.mood.cube.CubeMap
import org.syncloud.mood.cube.CubeMapLayout
import org.syncloud.mood.cube.FaceAxes
import org.syncloud.mood.cube.ScreenLayout
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.player.ConnectionStatus
import org.syncloud.mood.player.PlayerUiState
import org.syncloud.mood.progress.ProgressBadge
import org.syncloud.mood.progress.ProgressStage
import org.syncloud.mood.settings.MainView
import org.syncloud.mood.ui.circle.CirclePicker
import org.syncloud.mood.ui.cube.ActivityBadge
import org.syncloud.mood.ui.cube.CubeCanvas
import org.syncloud.mood.ui.cube.CubeMapView
import org.syncloud.mood.ui.cube.CubePalette
import org.syncloud.mood.ui.cube.NowPlayingStrip
import org.syncloud.mood.ui.cube.StatusLine
import kotlin.math.roundToInt

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    cube: CubeUiState,
    player: PlayerUiState,
    connection: ConnectionStatus,
    mainView: MainView,
    card: MainCard,
    engineError: String,
    badge: ProgressBadge?,
    stage: ProgressStage?,
    firstRun: FirstRun,
    lastError: String,
    firstRunDone: Boolean,
    log: EngineLog,
    onOpenSettings: () -> Unit,
    onLogIn: () -> Unit,
    onConnectSpotify: () -> Unit,
    onStartRun: () -> Unit,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val headerStyle = TextStyle(fontSize = 8.5.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
    val map = remember(viewModel.carousel) { CubeMap(viewModel.carousel) }
    val geometry = remember(map, density) {
        val widest = map.headers.maxOfOrNull { textMeasurer.measure(it, headerStyle).size.width.toFloat() } ?: 0f
        with(density) {
            CubeMapLayout(
                size = map.size,
                cell = MAP_CELL.toPx(),
                gap = MAP_GAP.toPx(),
                rowHeader = widest,
                columnHeader = widest,
                headerGap = MAP_HEADER_GAP.toPx(),
            )
        }
    }
    val cover by viewModel.cover.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf(IntSize.Zero) }
    var preview by remember { mutableStateOf<FaceAxes?>(null) }
    var holding by remember { mutableStateOf(false) }
    var hidden by rememberSaveable { mutableStateOf<FirstRun?>(null) }
    var explaining by rememberSaveable { mutableStateOf(false) }
    val sheet = if (explaining) stage else null
    LaunchedEffect(stage == null) {
        if (stage == null) explaining = false
    }
    BackHandler(enabled = sheet != null) {
        explaining = false
    }
    val status = when {
        holding -> "Hold to confirm"
        cube.loading -> "Finding songs…"
        cube.label.isNotBlank() -> cube.label
        mainView == MainView.CUBE -> "Tap the cube to play"
        else -> "Tap or draw through words, then the centre"
    }
    val hint = !holding && !cube.loading && cube.label.isBlank()
    val safeTop = WindowInsets.statusBars.getTop(density).toFloat()
    val safeBottom = WindowInsets.navigationBars.getBottom(density).toFloat()
    val layout = with(density) {
        ScreenLayout.compute(
            width = screen.width.toFloat(),
            height = screen.height.toFloat(),
            safeTop = safeTop,
            safeBottom = safeBottom,
            mapHeight = if (mainView == MainView.CUBE) geometry.height else 0f,
            statusHeight = STATUS_HEIGHT.toPx(),
            stripHeight = STRIP_HEIGHT.toPx(),
            margin = MARGIN.toPx(),
        )
    }

    Box(Modifier.fillMaxSize().onSizeChanged { screen = it }) {
        when (mainView) {
            MainView.CUBE -> {
                CubeCanvas(
                    cube = cube,
                    carousel = viewModel.carousel,
                    face = viewModel.face,
                    layout = layout.cube,
                    onTurn = viewModel::turnFace,
                    onPick = viewModel::playCube,
                    onPreview = { preview = it },
                    log = log,
                    modifier = Modifier.fillMaxSize(),
                )
                CubeMapView(
                    map = map,
                    geometry = geometry,
                    face = viewModel.face,
                    preview = preview,
                    choice = cube.choice,
                    textMeasurer = textMeasurer,
                    headerStyle = headerStyle,
                    modifier = Modifier
                        .offset { IntOffset(((screen.width - geometry.width) / 2f).roundToInt(), layout.mapTop.roundToInt()) }
                        .size(with(density) { geometry.width.toDp() }, with(density) { geometry.height.toDp() }),
                )
            }
            MainView.CIRCLE -> {
                val margin = with(density) { MARGIN.toPx() }
                CirclePicker(
                    dimensions = cube.dimensions,
                    areaLeft = margin,
                    areaTop = layout.areaTop,
                    areaRight = screen.width - margin,
                    areaBottom = layout.areaBottom,
                    loading = cube.loading,
                    selection = cube.circle,
                    onSelection = viewModel::setCircle,
                    onPlay = viewModel::playCircle,
                    onHolding = { holding = it },
                    log = log,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .offset { IntOffset(0, layout.statusTop.roundToInt()) }
                .fillMaxWidth()
                .padding(horizontal = GEAR_ROOM),
        ) {
            StatusLine(status, hint)
            if (cube.error.isNotBlank()) {
                Text(cube.error, color = CubePalette.muted, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            when (card) {
                MainCard.ENGINE_FAILED -> ActionCard("The app could not start: $engineError", "Settings", onOpenSettings)
                MainCard.LOGIN -> ActionCard("Not logged in to Spotify", "Log in", onLogIn)
                MainCard.CONNECT -> ActionCard(connection.label, "Connect", onConnectSpotify)
                MainCard.NONE -> Unit
            }
        }
        if (firstRun != FirstRun.NONE && hidden != firstRun) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(0, layout.areaTop.roundToInt()) }
                    .fillMaxWidth()
                    .height(with(density) { (layout.areaBottom - layout.areaTop).coerceAtLeast(0f).toDp() })
                    .padding(horizontal = MARGIN),
            ) {
                FirstRunPanel(
                    firstRun = firstRun,
                    stage = stage,
                    lastError = lastError,
                    onAction = onStartRun,
                    onHide = { hidden = firstRun },
                )
            }
        }
        if (badge != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 6.dp)
                    .width(GEAR_ROOM)
                    .height(GEAR_SIZE)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClickLabel = "Show what is happening") { explaining = true }
                    .testTag("progress-badge"),
            ) {
                ActivityBadge(badge)
            }
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 6.dp, end = 6.dp)
                .testTag("open-settings"),
        ) {
            Text("⚙", color = CubePalette.onSurface, fontSize = 22.sp)
        }
        ViewSwitch(
            current = mainView,
            onSwitch = viewModel::setMainView,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 6.dp + GEAR_SIZE, end = 6.dp)
                .testTag("view-switch"),
        )
        NowPlayingStrip(
            player = player,
            cover = cover,
            onLike = viewModel::toggleLike,
            onTogglePlay = viewModel::togglePlay,
            onNext = viewModel::next,
            onDislike = viewModel::dislikeAndSkip,
            modifier = Modifier.align(Alignment.BottomCenter).testTag("now-playing"),
        )
        if (sheet != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(SCRIM)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { explaining = false }
                    .testTag("progress-sheet-scrim"),
            )
            ProgressSheet(
                stage = sheet,
                firstRunDone = firstRunDone,
                onClose = { explaining = false },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 6.dp + GEAR_SIZE, start = 12.dp, end = 12.dp),
            )
        }
    }
}

@Composable
private fun ActionCard(text: String, action: String, onAction: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = CubePalette.surface, modifier = Modifier.widthIn(max = 320.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) {
            Text(
                text,
                color = CubePalette.muted,
                fontSize = 12.sp,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onAction) { Text(action, color = CubePalette.onSurface) }
        }
    }
}

private val MARGIN = 16.dp
private val MAP_CELL = 15.dp
private val MAP_GAP = 3.dp
private val MAP_HEADER_GAP = 6.dp
private val STATUS_HEIGHT = 34.dp
private val GEAR_ROOM = 60.dp
private val GEAR_SIZE = 48.dp
private val STRIP_HEIGHT = 72.dp
private val SCRIM = Color(0x66000000)
