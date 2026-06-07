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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polarhrwidget.R
import com.polarhrwidget.data.HrState
import com.polarhrwidget.service.BleConnectionService

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var permissionIssue by mutableStateOf<PermissionIssue?>(null)
    private var monitoringStarted by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val issue = currentPermissionIssue()
        permissionIssue = issue
        if (issue == null) {
            startMonitoring()
        } else {
            stopMonitoringService()
            monitoringStarted = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestPermissionsIfNeeded()

        setContent {
            val state by viewModel.hrState.collectAsState()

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
                        val issue = permissionIssue
                        if (issue != null) {
                            Text(
                                text = getString(issue.message),
                                color = Color.Gray,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 26.sp
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { openAppSettings() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.DarkGray
                                )
                            ) {
                                Text(getString(R.string.open_app_settings), color = Color.White)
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
                                        text = "BPM",
                                        color = Color.Gray,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Light
                                    )
                                }
                                HrState.Connecting -> Text(
                                    text = "Connecting to Polar H10...",
                                    color = Color.Gray,
                                    fontSize = 16.sp
                                )
                                HrState.Disconnected -> Text(
                                    text = "No Polar H10 found.\nPair it in Bluetooth Settings,\nthen reopen the app.",
                                    color = Color.Gray,
                                    fontSize = 16.sp,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 26.sp
                                )
                            }
                        }
                    }

                    if (monitoringStarted) {
                        Button(
                            onClick = { stopMonitoring() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 48.dp)
                        ) {
                            Text("Stop", color = Color.White)
                        }
                    }
                }
            }
        }
    }

    private fun requestPermissionsIfNeeded() {
        val required = listOf(
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.POST_NOTIFICATIONS
        )
        val missing = required.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            permissionIssue = null
            startMonitoring()
        } else {
            stopMonitoringService()
            monitoringStarted = false
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun startMonitoring() {
        startForegroundService(Intent(this, BleConnectionService::class.java))
        monitoringStarted = true
    }

    private fun stopMonitoring() {
        stopMonitoringService()
        monitoringStarted = false
        finish()
    }

    private fun stopMonitoringService() {
        val serviceIntent = Intent(this, BleConnectionService::class.java)
        stopService(serviceIntent)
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

    override fun onResume() {
        super.onResume()
        if (permissionIssue != null && currentPermissionIssue() == null) {
            permissionIssue = null
            startMonitoring()
        }
    }

    private enum class PermissionIssue(val message: Int) {
        BluetoothAndNotifications(R.string.bluetooth_and_notifications_required),
        Bluetooth(R.string.bluetooth_permission_required),
        Notifications(R.string.notification_permission_required)
    }
}
