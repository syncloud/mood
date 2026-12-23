package org.syncloud.mood

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.spotify.sdk.android.auth.AuthorizationClient
import org.syncloud.mood.player.BridgeService
import org.syncloud.mood.player.SpotifyApproval
import org.syncloud.mood.settings.AppIdentity
import org.syncloud.mood.settings.SigningFingerprint
import org.syncloud.mood.ui.AppTheme
import org.syncloud.mood.ui.MainApp
import org.syncloud.mood.ui.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        viewModelFactory {
            initializer { MainViewModel(Graph.bridge, Graph.settings, Graph.host, Graph.setup, Graph.login, Graph.refreshScheduler) }
        }
    }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { startBridge() }

    private val spotifyApproval =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val response = AuthorizationClient.getResponse(result.resultCode, result.data)
            Graph.bridge.approvalFinished(response.type, response.error)
        }

    private val approver: (String) -> Unit = { clientId ->
        spotifyApproval.launch(SpotifyApproval.intent(this, clientId))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.start()
        val identity = AppIdentity(packageName, SigningFingerprint.sha1(this))
        val log = Graph.log
        setContent {
            AppTheme {
                MainApp(viewModel, identity, log, ::openUrl, ::connectSpotify)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startBridge()
        }
    }

    override fun onStart() {
        super.onStart()
        Graph.bridge.foreground(approver)
    }

    override fun onStop() {
        Graph.bridge.background(approver)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadCube()
    }

    private fun startBridge() {
        ContextCompat.startForegroundService(this, Intent(this, BridgeService::class.java))
    }

    private fun connectSpotify() {
        Graph.bridge.connectByUser()
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "No browser found to open $url", Toast.LENGTH_LONG).show()
        }
    }
}
