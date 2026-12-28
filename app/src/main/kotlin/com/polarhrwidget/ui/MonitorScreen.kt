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
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

                DisplaySelector(viewModel.workoutSelected, viewModel::selectWorkout)
                val stopped = state == HrState.Stopped
                if (viewModel.workoutSelected) {
                    KeepScreenOnSwitch(viewModel.keepScreenOn, viewModel::changeKeepScreenOn)
                    if (!stopped) {
                        Button(onClick = onOpenWorkout, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.open_workout))
                        }
                    }
                }
                FilledTonalButton(
                    onClick = if (stopped) onStart else onStop,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        stringResource(
                            if (stopped) R.string.start_monitoring else R.string.stop_monitoring
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DisplaySelector(workoutSelected: Boolean, onSelectWorkout: (Boolean) -> Unit) {
    Text(
        text = stringResource(R.string.lock_screen),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.fillMaxWidth()
    )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = !workoutSelected,
            onClick = { onSelectWorkout(false) },
            shape = SegmentedButtonDefaults.itemShape(0, 2)
        ) { Text(stringResource(R.string.lockstar)) }
        SegmentedButton(
            selected = workoutSelected,
            onClick = { onSelectWorkout(true) },
            shape = SegmentedButtonDefaults.itemShape(1, 2)
        ) { Text(stringResource(R.string.workout_mode)) }
    }
    Text(
        text = stringResource(if (workoutSelected) R.string.workout_hint else R.string.lockstar_hint),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth()
    )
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
