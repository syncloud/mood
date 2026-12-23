package org.syncloud.mood

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.syncloud.mood.ui.AppTheme
import org.syncloud.mood.ui.CallbackScreen

class LoginCallbackActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                CallbackScreen("Logging in to Spotify…")
            }
        }
        Graph.login.handle(intent.dataString)
        lifecycleScope.launch {
            Graph.login.outcome.first { it != null }
            startActivity(
                Intent(this@LoginCallbackActivity, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
            finish()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        Graph.login.handle(intent.dataString)
    }
}
