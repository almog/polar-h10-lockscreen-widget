package com.polarhrwidget.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polarhrwidget.R
import com.polarhrwidget.data.HrState

@Composable
internal fun MonitorScreen(
    viewModel: MainViewModel,
    @StringRes permissionMessage: Int?,
    onOpenWorkout: () -> Unit,
    onOpenSettings: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit
) {
    MonitorSurface {
        BoxWithConstraints(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HeartLabel(R.string.sensor_name)
                Spacer(Modifier.weight(1f))
                if (permissionMessage != null) {
                    StatusText(permissionMessage)
                    Button(onClick = onOpenSettings) {
                        Text(stringResource(R.string.open_app_settings))
                    }
                    Spacer(Modifier.weight(1f))
                    return@Column
                }

                val state = viewModel.hrState.collectAsStateWithLifecycle().value
                if (state is HrState.Connected) {
                    BpmNumber(state.bpm.toString(), expanded = false)
                    Text(
                        text = stringResource(R.string.bpm_unit),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 20.sp
                    )
                } else {
                    StatusText(state.statusMessage())
                }
                Spacer(Modifier.weight(1f))

                Text(
                    text = stringResource(R.string.workout_mode),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.workout_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
                KeepScreenOnSwitch(viewModel.keepScreenOn, viewModel::changeKeepScreenOn)
                val stopped = state == HrState.Stopped
                if (!stopped) {
                    Button(onClick = onOpenWorkout, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.open_workout))
                    }
                }
                FilledTonalButton(
                    onClick = if (stopped) onStart else onStop,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val label = if (stopped) R.string.start_monitoring else R.string.stop_monitoring
                    Text(stringResource(label))
                }
                LockStarGuide()
            }
        }
    }
}

@Composable
private fun LockStarGuide() {
    var showGuide by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { showGuide = true }) {
        Text(stringResource(R.string.lockstar_setup))
    }
    if (showGuide) {
        AlertDialog(
            onDismissRequest = { showGuide = false },
            title = { Text(stringResource(R.string.lockstar_setup)) },
            text = { Text(stringResource(R.string.lockstar_hint)) },
            confirmButton = {
                TextButton(onClick = { showGuide = false }) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        )
    }
}

@Composable
private fun KeepScreenOnSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.keep_screen_on), Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}
