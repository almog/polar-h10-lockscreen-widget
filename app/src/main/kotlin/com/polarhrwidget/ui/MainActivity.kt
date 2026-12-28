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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.polarhrwidget.R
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
            MonitorScreen(
                viewModel = viewModel,
                permissionMessage = permissionIssue?.message,
                onOpenWorkout = { startActivity(Intent(this, WorkoutActivity::class.java)) },
                onOpenSettings = ::openAppSettings,
                onStart = { refreshPermissions(startRequested = true) },
                onStop = ::stopMonitoring
            )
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
