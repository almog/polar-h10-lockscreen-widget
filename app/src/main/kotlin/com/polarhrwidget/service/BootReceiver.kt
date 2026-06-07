package com.polarhrwidget.service

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (
            intent.action == Intent.ACTION_BOOT_COMPLETED &&
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        ) {
            try {
                context.startForegroundService(Intent(context, BleConnectionService::class.java))
            } catch (e: RuntimeException) {
                Log.e(TAG, "Unable to restart heart-rate monitoring after boot", e)
            }
        }
    }

    private companion object {
        const val TAG = "PolarHR"
    }
}
