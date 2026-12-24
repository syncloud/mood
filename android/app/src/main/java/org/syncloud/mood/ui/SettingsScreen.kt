package org.syncloud.mood.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.syncloud.mood.engine.EngineStatus
import org.syncloud.mood.engine.storage.StorageStats
import org.syncloud.mood.host.HostStage
import org.syncloud.mood.host.HostStatus
import org.syncloud.mood.settings.AppIdentity
import org.syncloud.mood.settings.SetupEntry
import org.syncloud.mood.settings.Settings
import org.syncloud.mood.settings.SpotifyAppSetup
import org.syncloud.mood.setup.ClientIdCheck
import org.syncloud.mood.setup.SetupInstructions

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    ui: MainUiState,
    host: HostStatus,
    settings: Settings,
    identity: AppIdentity,
    onOpenUrl: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val setup = remember(identity) { SpotifyAppSetup.entries(identity.packageName, identity.sha1) }
    var clientId by remember(settings.clientId) { mutableStateOf(settings.clientId) }
    val problem = ClientIdCheck.problem(clientId)
    val idle = ui.busy.isEmpty()
    val ready = host.stage == HostStage.READY
    LaunchedEffect(ready) { if (ready) viewModel.measureStorage() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("settings-scroll"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (host.stage == HostStage.FAILED) {
            Text("The app could not start", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
            Text(host.error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            Text("Background refreshes stay off until the app starts. Restart the app to try again.", style = MaterialTheme.typography.bodySmall)
            HorizontalDivider()
        }
        Text("Spotify", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = clientId,
            onValueChange = { clientId = ClientIdCheck.clean(it) },
            label = { Text("Spotify client ID") },
            singleLine = true,
            isError = problem != null,
            supportingText = { Text(problem ?: "Changing it logs out of Spotify and continues the setup at the Android package step") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = { viewModel.saveClientId(clientId) },
            enabled = idle && ready && ClientIdCheck.valid(clientId) && clientId != settings.clientId,
        ) { Text("Save") }
        LoginLines(ui.status)
        StorageLine(ui.storage)

        HorizontalDivider()
        Text("Setup", style = MaterialTheme.typography.titleMedium)
        Button(onClick = viewModel::restartSetup) { Text("Run setup again") }

        HorizontalDivider()
        Text("Set up your Spotify app", style = MaterialTheme.typography.titleMedium)
        Text(
            "Your app on developer.spotify.com needs these values.",
            style = MaterialTheme.typography.bodySmall,
        )
        setup.forEach { entry -> SetupRow(entry) { clipboard.setText(AnnotatedString(entry.value)) } }
        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(SetupInstructions.text(identity.packageName, identity.sha1))) }) {
            Text("Copy all steps")
        }

        HorizontalDivider()
        Text(
            "Audio analysis models: Essentia, Music Technology Group, Universitat Pompeu Fabra · CC BY-NC-SA 4.0",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Open the Essentia models page") { onOpenUrl(ESSENTIA_MODELS) }
                .testTag("settings-credits"),
        )
    }
}

@Composable
private fun SetupRow(entry: SetupEntry, onCopy: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(entry.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(entry.value.ifBlank { "unknown" }, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
        }
        TextButton(onClick = onCopy, enabled = entry.value.isNotBlank()) { Text("Copy") }
    }
}

@Composable
private fun StorageLine(stats: StorageStats?) {
    if (stats == null) return
    val locale = LocalConfiguration.current.locales[0]
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Storage", style = MaterialTheme.typography.bodyMedium)
        Text(StorageText.of(stats, locale), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LoginLines(status: EngineStatus?) {
    if (status == null) return
    Text(
        if (status.spotifyConnected) "Logged in to Spotify" else "Not logged in to Spotify",
        style = MaterialTheme.typography.bodyMedium,
    )
    if (status.lastError.isNotBlank()) {
        Text("Last refresh error: ${status.lastError}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

private const val ESSENTIA_MODELS = "https://essentia.upf.edu/models.html"
