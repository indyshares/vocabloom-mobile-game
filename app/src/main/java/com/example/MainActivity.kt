package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.EnglishFlashcardApp
import com.example.ui.theme.EnglishFlashcardTheme
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    private var observedApp: EnglishFlashcardApplication? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as EnglishFlashcardApplication
        observedApp = app
        lifecycle.addObserver(app.container.gameAudioManager)
        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app.container)
            )
            val homeState by mainViewModel.homeState.collectAsStateWithLifecycle()
            val graphicsConfig = remember(homeState.settings.graphicsProfileMode) {
                app.container.resolveGraphicsRuntimeConfig(homeState.settings.graphicsProfileMode)
            }
            EnglishFlashcardTheme(
                themeMode = homeState.settings.themeMode,
                graphicsConfig = graphicsConfig
            ) {
                EnglishFlashcardApp(
                    container = app.container,
                    mainViewModel = mainViewModel
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        observedApp?.container?.frameTimingMonitor?.attachToWindow(window)
    }

    override fun onStop() {
        observedApp?.container?.frameTimingMonitor?.detachFromWindow(window)
        super.onStop()
    }

    override fun onDestroy() {
        observedApp?.container?.frameTimingMonitor?.release()
        observedApp?.container?.gameAudioManager?.let { lifecycle.removeObserver(it) }
        super.onDestroy()
    }
}
