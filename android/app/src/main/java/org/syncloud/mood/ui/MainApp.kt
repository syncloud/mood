package org.syncloud.mood.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.progress.ProgressBadge
import org.syncloud.mood.progress.ProgressStage
import org.syncloud.mood.settings.AppIdentity
import org.syncloud.mood.setup.SetupStep
import org.syncloud.mood.ui.setup.SetupWizardScreen

@Composable
fun MainApp(viewModel: MainViewModel, identity: AppIdentity, log: EngineLog, onOpenUrl: (String) -> Unit, onConnectSpotify: () -> Unit) {
    val loaded by viewModel.loaded.collectAsStateWithLifecycle()
    if (loaded) MainContent(viewModel, identity, log, onOpenUrl, onConnectSpotify)
}

@Composable
private fun MainContent(viewModel: MainViewModel, identity: AppIdentity, log: EngineLog, onOpenUrl: (String) -> Unit, onConnectSpotify: () -> Unit) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val cube by viewModel.cube.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val host by viewModel.host.collectAsStateWithLifecycle()
    val activity by viewModel.activity.collectAsStateWithLifecycle()
    val player by viewModel.player.collectAsStateWithLifecycle()
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    val setup by viewModel.setup.collectAsStateWithLifecycle()
    val login by viewModel.login.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val wizard = !setup.finished

    LaunchedEffect(wizard) {
        if (wizard) showSettings = false else viewModel.loadCube()
    }

    LaunchedEffect(ui.message) {
        if (ui.message.isNotBlank()) {
            snackbar.showSnackbar(ui.message)
            viewModel.dismissMessage()
        }
    }

    LaunchedEffect(ui.link) {
        if (ui.link.isNotBlank()) {
            onOpenUrl(ui.link)
            viewModel.linkOpened()
        }
    }

    BackHandler(enabled = wizard && setup.canGoBack) {
        viewModel.setupBack()
    }

    BackHandler(enabled = !wizard && showSettings) {
        showSettings = false
        viewModel.loadCube()
    }

    Scaffold(
        modifier = Modifier.exposeTestTags(),
        snackbarHost = { MessageHost(snackbar, Modifier.padding(bottom = if (wizard || showSettings) 0.dp else MESSAGE_LIFT)) },
        containerColor = if (showSettings && !wizard) MaterialTheme.colorScheme.background else Color.Transparent,
    ) { padding ->
        if (wizard) {
            SetupWizardScreen(
                viewModel = viewModel,
                setup = setup,
                savedClientId = settings.clientId,
                mainView = settings.mainView,
                status = ui.status,
                host = host,
                connection = connection,
                login = login,
                busy = ui.busy,
                identity = identity,
                log = log,
                onOpenUrl = onOpenUrl,
                onConnectSpotify = onConnectSpotify,
            )
        } else if (!showSettings) {
            MainScreen(
                viewModel = viewModel,
                cube = cube,
                player = player,
                connection = connection,
                mainView = settings.mainView,
                card = MainCard.of(host, ui.status?.spotifyConnected, connection),
                engineError = host.error,
                badge = ProgressBadge.of(activity),
                stage = ProgressStage.of(activity),
                firstRun = FirstRun.of(host, ui.status),
                lastError = ui.status?.lastError.orEmpty(),
                firstRunDone = ui.status?.firstRunDone == true,
                log = log,
                onOpenSettings = { showSettings = true },
                onLogIn = { viewModel.goToSetupStep(SetupStep.LOGIN) },
                onConnectSpotify = onConnectSpotify,
                onStartRun = viewModel::startRun,
            )
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .testTag("settings-screen")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                    TextButton(
                        onClick = {
                            showSettings = false
                            viewModel.loadCube()
                        },
                        modifier = Modifier.testTag("close-settings"),
                    ) { Text("←", style = MaterialTheme.typography.titleLarge) }
                    Text("Settings", style = MaterialTheme.typography.titleLarge)
                }
                if (ui.busy.isNotBlank()) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(
                        ui.busy,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                SettingsScreen(viewModel, ui, host, settings, identity, onOpenUrl)
            }
        }
    }
}

private val MESSAGE_LIFT = 72.dp
