package com.polarhrwidget.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.polarhrwidget.R
import com.polarhrwidget.data.HrState
import com.polarhrwidget.service.BleConnectionService

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val serviceIntent by lazy { Intent(this, BleConnectionService::class.java) }
    private var permissionIssue by mutableStateOf<PermissionIssue?>(null)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshPermissions() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Restoring an existing screen must respect a Stop from the notification.
        refreshPermissions(
            startRequested = savedInstanceState == null,
            previouslyMissing = savedInstanceState?.getBoolean(AWAITING_PERMISSIONS) == true
        )

        setContent {
            val state by viewModel.hrState.collectAsStateWithLifecycle()
            val issue = permissionIssue

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (issue != null) {
                            StatusText(issue.message)
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { openAppSettings() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.DarkGray
                                )
                            ) {
                                Text(stringResource(R.string.open_app_settings), color = Color.White)
                            }
                        } else {
                            when (val s = state) {
                                is HrState.Connected -> {
                                    Text(
                                        text = "${s.bpm}",
                                        color = Color.White,
                                        fontSize = 96.sp,
                                        fontWeight = FontWeight.Light
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(R.string.bpm_unit),
                                        color = Color.Gray,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Light
                                    )
                                }
                                HrState.Stopped -> StatusText(R.string.monitoring_stopped)
                                HrState.NoSignal -> StatusText(R.string.no_signal)
                                HrState.Connecting -> StatusText(R.string.connecting)
                                HrState.Disconnected -> StatusText(R.string.disconnected)
                            }
                        }
                    }

                    if (issue == null) {
                        val stopped = state == HrState.Stopped
                        Button(
                            onClick = {
                                if (stopped) refreshPermissions(startRequested = true)
                                else stopMonitoring()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 48.dp)
                        ) {
                            Text(
                                stringResource(if (stopped) R.string.start else R.string.stop),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(AWAITING_PERMISSIONS, permissionIssue != null)
        super.onSaveInstanceState(outState)
    }

    private fun refreshPermissions(
        startRequested: Boolean = false,
        previouslyMissing: Boolean = permissionIssue != null
    ) {
        val issue = currentPermissionIssue()
        permissionIssue = issue
        if (issue != null) {
            if (!previouslyMissing || startRequested) stopService(serviceIntent)
            if (startRequested) permissionLauncher.launch(issue.permissions)
        } else if (startRequested || previouslyMissing) {
            startForegroundService(serviceIntent)
        }
    }

    private fun stopMonitoring() {
        stopService(serviceIntent)
        finish()
    }

    private fun currentPermissionIssue(): PermissionIssue? {
        val bluetoothGranted =
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        val notificationsGranted =
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        return when {
            !bluetoothGranted && !notificationsGranted -> PermissionIssue.BluetoothAndNotifications
            !bluetoothGranted -> PermissionIssue.Bluetooth
            !notificationsGranted -> PermissionIssue.Notifications
            else -> null
        }
    }

    private fun openAppSettings() {
        startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null)
            )
        )
    }

    private enum class PermissionIssue(@StringRes val message: Int, val permissions: Array<String>) {
        BluetoothAndNotifications(
            R.string.bluetooth_and_notifications_required,
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.POST_NOTIFICATIONS)
        ),
        Bluetooth(
            R.string.bluetooth_permission_required,
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT)
        ),
        Notifications(
            R.string.notification_permission_required,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS)
        )
    }

    private companion object {
        const val AWAITING_PERMISSIONS = "awaiting_permissions"
    }
}

@Composable
private fun StatusText(@StringRes message: Int) {
    Text(
        text = stringResource(message),
        color = Color.Gray,
        fontSize = 16.sp,
        textAlign = TextAlign.Center,
        lineHeight = 26.sp
    )
}
