package org.syncloud.mood.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.syncloud.mood.engine.EngineStatus
import org.syncloud.mood.engine.log.EngineLog
import org.syncloud.mood.host.HostStage
import org.syncloud.mood.host.HostStatus
import org.syncloud.mood.cube.CubeFrameSource
import org.syncloud.mood.gl.CubeGlView
import org.syncloud.mood.gl.GlRequester
import org.syncloud.mood.player.ConnectionState
import org.syncloud.mood.player.ConnectionStatus
import org.syncloud.mood.settings.AppIdentity
import org.syncloud.mood.settings.MainView
import org.syncloud.mood.setup.ClientIdCheck
import org.syncloud.mood.setup.LoginDiagnosis
import org.syncloud.mood.setup.LoginOutcome
import org.syncloud.mood.setup.SetupAdvice
import org.syncloud.mood.setup.SetupFacts
import org.syncloud.mood.setup.SetupInstructions
import org.syncloud.mood.setup.SetupProgress
import org.syncloud.mood.setup.SetupStep
import org.syncloud.mood.ui.MainViewModel
import org.syncloud.mood.ui.cube.CubePalette

@Composable
fun SetupWizardScreen(
    viewModel: MainViewModel,
    setup: SetupProgress,
    savedClientId: String,
    mainView: MainView,
    status: EngineStatus?,
    host: HostStatus,
    connection: ConnectionStatus,
    login: LoginOutcome?,
    busy: String,
    identity: AppIdentity,
    log: EngineLog,
    onOpenUrl: (String) -> Unit,
    onConnectSpotify: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val packageName = identity.packageName
    val sha1 = identity.sha1
    val source = remember { CubeFrameSource() }
    val requester = remember { GlRequester() }
    var draft by rememberSaveable(savedClientId) { mutableStateOf(savedClientId) }
    val copy: (String) -> Unit = { clipboard.setText(AnnotatedString(it)) }
    val loggedIn = status?.spotifyConnected == true
    val facts = SetupFacts(
        clientIdSaved = ClientIdCheck.valid(savedClientId),
        loggedIn = loggedIn,
        appConnected = connection.state == ConnectionState.CONNECTED,
    )

    Box(Modifier.fillMaxSize()) {
        CubeGlView(source, requester, log, Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
                ProgressDots(setup.number, SetupProgress.TOTAL)
                Spacer(Modifier.weight(1f))
                Text("${setup.number} of ${SetupProgress.TOTAL}", color = CubePalette.muted, fontSize = 12.sp)
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("setup-step-" + setup.step.name.lowercase())
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .widthIn(max = 560.dp),
            ) {
                if (host.stage == HostStage.FAILED) {
                    AdviceCard(SetupAdvice("The app could not start: ${host.error}. Restart the app to try again."), {})
                }
                when (setup.step) {
                    SetupStep.WELCOME -> WelcomeStep { copy(SetupInstructions.text(packageName, sha1)) }
                    SetupStep.DEVELOPER -> DeveloperStep(onOpenUrl, viewModel::reuseExistingApp)
                    SetupStep.CREATE_APP -> CreateAppStep(packageName, sha1, copy)
                    SetupStep.CLIENT_ID -> ClientIdStep(draft, { draft = it }) {
                        clipboard.getText()?.text?.let { draft = ClientIdCheck.clean(it) }
                    }
                    SetupStep.ANDROID_PACKAGE -> AndroidPackageStep(savedClientId, setup.reusedApp, packageName, sha1, onOpenUrl, copy)
                    SetupStep.LOGIN -> LoginStep(
                        loggedIn = loggedIn,
                        advice = LoginDiagnosis.advise(loggedIn, login?.error.orEmpty(), status?.lastError.orEmpty(), setup.redirectStep),
                        redirectStep = setup.redirectStep,
                        busy = busy.isNotEmpty() || host.stage != HostStage.READY,
                        onLogIn = viewModel::logIn,
                        onGo = viewModel::goToSetupStep,
                    )
                    SetupStep.SPOTIFY_APP -> SpotifyAppStep(connection, onConnectSpotify, viewModel::skipSpotifyApp, viewModel::goToSetupStep)
                    SetupStep.CHOOSE_VIEW -> ChooseViewStep(mainView, viewModel::setMainView)
                    SetupStep.DONE -> DoneStep(mainView)
                }
                if (busy.isNotEmpty()) StepNote(busy)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                if (setup.canGoBack) QuietButton("Back", viewModel::setupBack)
                Spacer(Modifier.weight(1f))
                val next = Modifier.testTag("setup-next")
                when (setup.step) {
                    SetupStep.CLIENT_ID -> PrimaryButton(
                        "Next",
                        { viewModel.submitClientId(draft) },
                        enabled = busy.isEmpty() && host.stage == HostStage.READY && ClientIdCheck.valid(draft),
                        modifier = next,
                    )
                    SetupStep.DONE -> PrimaryButton("Start", { viewModel.setupNext(facts) }, modifier = next)
                    else -> PrimaryButton("Next", { viewModel.setupNext(facts) }, enabled = setup.canAdvance(facts), modifier = next)
                }
            }
        }
    }
}
