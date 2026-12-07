package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.AppThemeMode
import com.example.data.BackgroundMode
import com.example.data.SettingsRepository
import com.example.data.resolveBackgroundPrimaryColor
import com.example.ui.MainScreen
import com.example.ui.SvitloViewModel
import com.example.ui.theme.SvitloCherkasyTheme
import com.example.widget.SvitloAppWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: SvitloViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.settingsState
                    .map { it.autoSyncEnabled to it.autoSyncIntervalMinutes }
                    .distinctUntilChanged()
                    .collectLatest { (enabled, intervalMinutes) ->
                        if (!enabled) return@collectLatest
                        val intervalMs = intervalMinutes.coerceIn(
                            SettingsRepository.MIN_AUTO_SYNC_INTERVAL_MINUTES,
                            SettingsRepository.MAX_AUTO_SYNC_INTERVAL_MINUTES
                        ) * 60_000L
                        while (isActive) {
                            delay(intervalMs)
                            viewModel.refreshAll(isUserTriggered = false)
                            SvitloAppWidgetProvider.updateAllWidgets(applicationContext)
                        }
                    }
            }
        }

        setContent {
            val settings by viewModel.settingsState.collectAsStateWithLifecycle()
            val uiCustomization by viewModel.uiCustomization.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            val useDarkSystemBars = if (uiCustomization.bgMode != BackgroundMode.SYSTEM) {
                resolveBackgroundPrimaryColor(uiCustomization).luminance() < 0.5f
            } else {
                darkTheme
            }
            DisposableEffect(useDarkSystemBars) {
                val barStyle = if (useDarkSystemBars) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                onDispose {}
            }
            SvitloCherkasyTheme(darkTheme = darkTheme) {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}
