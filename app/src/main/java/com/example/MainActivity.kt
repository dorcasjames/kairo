package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.device.KairoLaunchIntents
import com.example.ui.KairoApp
import com.example.ui.KairoViewModel
import com.example.ui.theme.KairoTheme

class MainActivity : FragmentActivity() {

    private val viewModel: KairoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModels, or AI calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        viewModel.handleLaunchIntentMode(intent?.getStringExtra(KairoLaunchIntents.EXTRA_LAUNCH_MODE))

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            KairoTheme(
                themeMode = settings.themeMode,
                accentOption = settings.accentColor,
                backgroundStyle = settings.backgroundStyle,
                textSizeOption = settings.textSize,
                animationPreference = settings.animationPreference,
                uiDensityOption = settings.uiDensity
            ) {
                KairoApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleLaunchIntentMode(intent.getStringExtra(KairoLaunchIntents.EXTRA_LAUNCH_MODE))
    }
}
