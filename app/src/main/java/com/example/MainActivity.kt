package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.share.ShareIntentLauncher
import com.example.ui.RelayApp
import com.example.ui.RelayViewModel
import com.example.ui.theme.RelayTheme

class MainActivity : ComponentActivity() {

    private val viewModel: RelayViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            handleShareIntentIfPresent(intent)
        }

        setContent {
            RelayTheme {
                RelayApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntentIfPresent(intent)
    }

    private fun handleShareIntentIfPresent(intent: Intent?) {
        val payload = ShareIntentLauncher.extractIncomingShare(intent) ?: return
        viewModel.handleIncomingShare(payload)
    }
}
