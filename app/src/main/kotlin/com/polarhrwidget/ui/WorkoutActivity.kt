package com.polarhrwidget.ui

import android.os.Bundle
import android.view.WindowInsets as PlatformInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.polarhrwidget.R
import com.polarhrwidget.data.HrState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Only this screen can appear over the keyguard. Exiting leaves monitoring running. */
class WorkoutActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (viewModel.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        setContent {
            val state by viewModel.hrState.collectAsStateWithLifecycle()
            WorkoutScreen(state, onExit = ::finish)
        }
        window.insetsController?.apply {
            systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(PlatformInsets.Type.systemBars())
        }

        // Stop from the notification must close the display even while the screen is off.
        lifecycleScope.launch {
            viewModel.hrState.first { it == HrState.Stopped }
            finish()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkoutScreen(state: HrState, onExit: () -> Unit) {
    MonitorSurface {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                // Transient navigation buttons overlay the app when revealed by a swipe.
                .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HeartLabel(R.string.bpm_unit)
            val reading = (state as? HrState.Connected)?.bpm?.toString()
                ?: stringResource(R.string.bpm_placeholder)
            BpmNumber(reading, expanded = true, modifier = Modifier.fillMaxWidth().weight(1f))
            if (state !is HrState.Connected) StatusText(state.statusMessage())
            FilledTonalButton(onClick = onExit) {
                Text(stringResource(R.string.exit_workout))
            }
        }
    }
}
