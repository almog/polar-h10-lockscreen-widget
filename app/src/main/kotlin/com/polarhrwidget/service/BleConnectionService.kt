package com.polarhrwidget.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import com.polarhrwidget.HrApplication
import com.polarhrwidget.R
import com.polarhrwidget.data.HrState
import com.polarhrwidget.ui.MainActivity
import com.polarhrwidget.widget.HeartRateWidget
import java.util.UUID

class BleConnectionService : Service() {

    private var gatt: BluetoothGatt? = null
    private val reconnectHandler = Handler(Looper.getMainLooper())
    private val repository get() = (application as HrApplication).repository
    private lateinit var mediaSession: MediaSession
    private var isShuttingDown = false
    private var lastPublishedState: HrState? = null
    private val connectRunnable = Runnable(::attemptConnect)
    private val connectionTimeoutRunnable = Runnable {
        gatt?.let { failConnection(it, "Connection timed out") }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (!isCurrentGatt(gatt)) {
                closeGatt(gatt)
                return
            }
            if (!hasBluetoothConnectPermission()) {
                handleMissingBluetoothPermission()
                return
            }
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        failConnection(gatt, "GATT connection failed: status=$status")
                        return
                    }
                    Log.i(TAG, "GATT connected, discovering services")
                    updateState(HrState.Connecting)
                    val discoveryStarted = try {
                        gatt.discoverServices()
                    } catch (e: SecurityException) {
                        handleMissingBluetoothPermission(e)
                        return
                    }
                    if (!discoveryStarted) {
                        failConnection(gatt, "Unable to start service discovery")
                    }
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    failConnection(gatt, "GATT disconnected: status=$status")
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (!isCurrentGatt(gatt)) return
            if (!hasBluetoothConnectPermission()) {
                handleMissingBluetoothPermission()
                return
            }
            if (status != BluetoothGatt.GATT_SUCCESS) {
                failConnection(gatt, "Service discovery failed: status=$status")
                return
            }
            val hrChar = gatt.getService(HR_SERVICE_UUID)
                ?.getCharacteristic(HR_MEASUREMENT_UUID)
            if (hrChar == null) {
                failConnection(gatt, "HR characteristic not found")
                return
            }
            val ok = try {
                gatt.setCharacteristicNotification(hrChar, true)
            } catch (e: SecurityException) {
                handleMissingBluetoothPermission(e)
                return
            }
            if (!ok) {
                failConnection(gatt, "Unable to enable local HR notifications")
                return
            }
            val cccd = hrChar.getDescriptor(CCCD_UUID)
            if (cccd != null) {
                val result = try {
                    gatt.writeDescriptor(
                        cccd,
                        BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    )
                } catch (e: SecurityException) {
                    handleMissingBluetoothPermission(e)
                    return
                }
                if (result != BluetoothStatusCodes.SUCCESS) {
                    failConnection(gatt, "Unable to write CCCD: status=$result")
                }
            } else {
                failConnection(gatt, "CCCD descriptor not found")
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            if (!isCurrentGatt(gatt) || descriptor.uuid != CCCD_UUID) return
            if (status != BluetoothGatt.GATT_SUCCESS) {
                failConnection(gatt, "CCCD write failed: status=$status")
            } else {
                Log.i(TAG, "Heart-rate notifications enabled")
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (
                isCurrentGatt(gatt) &&
                characteristic.uuid == HR_MEASUREMENT_UUID &&
                value.isNotEmpty()
            ) {
                val flags = value[0].toInt()
                val hr = if (flags and 0x01 == 0) {
                    if (value.size > 1) value[1].toInt() and 0xFF else return
                } else {
                    if (value.size > 2) {
                        (value[1].toInt() and 0xFF) or ((value[2].toInt() and 0xFF) shl 8)
                    } else return
                }
                Log.i(TAG, "HR: $hr bpm")
                if (hr > 0) {
                    cancelConnectionTimeout()
                    updateState(HrState.Connected(hr))
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        if (!hasBluetoothConnectPermission()) {
            Log.w(TAG, "Not starting without BLUETOOTH_CONNECT permission")
            stopSelf()
            return
        }
        if (!hasNotificationPermission()) {
            Log.w(TAG, "Not starting without POST_NOTIFICATIONS permission")
            stopSelf()
            return
        }
        mediaSession = MediaSession(this, "PolarHR").apply {
            setPlaybackState(
                PlaybackState.Builder()
                    .setState(PlaybackState.STATE_PLAYING, 0, 1f)
                    .addCustomAction(
                        PlaybackState.CustomAction.Builder(
                            ACTION_STOP, "Stop", android.R.drawable.ic_menu_close_clear_cancel
                        ).build()
                    )
                    .build()
            )
            setCallback(object : MediaSession.Callback() {
                override fun onCustomAction(action: String, extras: Bundle?) {
                    if (action == ACTION_STOP) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            })
            isActive = true
        }
        createNotificationChannel()
        try {
            startForeground(NOTIFICATION_ID, buildNotification(HrState.Connecting))
        } catch (e: SecurityException) {
            Log.e(TAG, "Unable to start connected-device foreground service", e)
            mediaSession.isActive = false
            mediaSession.release()
            stopSelf()
            return
        }
        scheduleConnect(immediate = true)
    }

    private fun scheduleConnect(immediate: Boolean) {
        if (isShuttingDown) return
        reconnectHandler.removeCallbacks(connectRunnable)
        val delay = if (immediate) 0L else RECONNECT_DELAY_MS
        reconnectHandler.postDelayed(connectRunnable, delay)
    }

    @SuppressLint("MissingPermission")
    private fun attemptConnect() {
        if (!hasBluetoothConnectPermission()) {
            handleMissingBluetoothPermission()
            return
        }
        val device = try {
            findBondedH10()
        } catch (e: SecurityException) {
            handleMissingBluetoothPermission(e)
            return
        }
        if (device == null) {
            Log.i(TAG, "No bonded Polar H10 found, retrying in ${RECONNECT_DELAY_MS}ms")
            updateState(HrState.Disconnected)
            scheduleConnect(immediate = false)
            return
        }
        try {
            Log.i(TAG, "Connecting to ${device.name} [${device.address}]")
            updateState(HrState.Connecting)
            val previousGatt = gatt
            gatt = null
            closeGatt(previousGatt)
            val newGatt =
                device.connectGatt(this, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
            if (newGatt == null) {
                Log.e(TAG, "connectGatt returned null")
                updateState(HrState.Disconnected)
                scheduleConnect(immediate = false)
                return
            }
            gatt = newGatt
            reconnectHandler.removeCallbacks(connectionTimeoutRunnable)
            reconnectHandler.postDelayed(connectionTimeoutRunnable, CONNECTION_TIMEOUT_MS)
        } catch (e: SecurityException) {
            handleMissingBluetoothPermission(e)
        }
    }

    @SuppressLint("MissingPermission")
    private fun findBondedH10(): BluetoothDevice? {
        val adapter = getSystemService(BluetoothManager::class.java).adapter ?: return null
        return adapter.bondedDevices.firstOrNull { it.name?.startsWith("Polar H10") == true }
    }

    private fun hasBluetoothConnectPermission(): Boolean =
        checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    private fun hasNotificationPermission(): Boolean =
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun handleMissingBluetoothPermission(error: SecurityException? = null) {
        if (error == null) {
            Log.w(TAG, "BLUETOOTH_CONNECT permission is not granted")
        } else {
            Log.e(TAG, "BLUETOOTH_CONNECT permission was revoked", error)
        }
        isShuttingDown = true
        reconnectHandler.removeCallbacksAndMessages(null)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun isCurrentGatt(candidate: BluetoothGatt): Boolean =
        !isShuttingDown && candidate === gatt

    private fun failConnection(failedGatt: BluetoothGatt, reason: String) {
        if (!isCurrentGatt(failedGatt)) {
            closeGatt(failedGatt)
            return
        }
        Log.w(TAG, "$reason; retrying in ${RECONNECT_DELAY_MS}ms")
        cancelConnectionTimeout()
        gatt = null
        closeGatt(failedGatt)
        updateState(HrState.Disconnected)
        scheduleConnect(immediate = false)
    }

    private fun cancelConnectionTimeout() {
        reconnectHandler.removeCallbacks(connectionTimeoutRunnable)
    }

    @SuppressLint("MissingPermission")
    private fun closeGatt(gatt: BluetoothGatt?) {
        if (gatt == null || !hasBluetoothConnectPermission()) return
        try {
            gatt.close()
        } catch (e: SecurityException) {
            Log.w(TAG, "Permission was revoked while closing GATT", e)
        }
    }

    @Synchronized
    private fun updateState(state: HrState) {
        if (!hasNotificationPermission()) {
            Log.w(TAG, "POST_NOTIFICATIONS permission was revoked")
            isShuttingDown = true
            reconnectHandler.removeCallbacksAndMessages(null)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        if (state == lastPublishedState) return
        lastPublishedState = state
        repository.emit(state)
        HeartRateWidget.updateAll(applicationContext, state)

        val (title, subtitle) = when (state) {
            is HrState.Connected -> "${state.bpm} BPM" to "Heart Rate"
            HrState.Connecting   -> "Connecting…" to "Looking for Polar H10"
            HrState.Disconnected -> "Disconnected" to "Polar H10 not found"
        }
        mediaSession.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
                .build()
        )

        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(state))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isShuttingDown = true
        repository.emit(HrState.Disconnected)
        HeartRateWidget.updateAll(applicationContext, HrState.Disconnected)
        if (::mediaSession.isInitialized) {
            mediaSession.isActive = false
            mediaSession.release()
        }
        reconnectHandler.removeCallbacksAndMessages(null)
        closeGatt(gatt)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.deleteNotificationChannel("hr_monitoring")
        nm.deleteNotificationChannel("hr_monitoring_v2")
        nm.deleteNotificationChannel("hr_monitoring_v3")
        nm.deleteNotificationChannel("hr_monitoring_v4")

        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(state: HrState): Notification {
        val (title, text) = when (state) {
            is HrState.Connected -> "${state.bpm} BPM" to "Heart Rate"
            HrState.Connecting   -> "Connecting…" to "Looking for Polar H10"
            HrState.Disconnected -> "Disconnected" to "Polar H10 not found — retrying"
        }
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_heart_rate)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_STATUS)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setStyle(Notification.MediaStyle().setMediaSession(mediaSession.sessionToken))
            .build()
    }

    companion object {
        const val ACTION_STOP = "com.polarhrwidget.action.STOP"
        private const val TAG = "PolarHR"
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "hr_monitoring_v5"
        private const val RECONNECT_DELAY_MS = 3_000L
        private const val CONNECTION_TIMEOUT_MS = 20_000L

        private val HR_SERVICE_UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        private val HR_MEASUREMENT_UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        private val CCCD_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
