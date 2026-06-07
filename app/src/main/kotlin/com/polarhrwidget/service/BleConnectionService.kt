package com.polarhrwidget.service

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
import android.content.Intent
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

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.i(TAG, "GATT connected, discovering services")
                    updateState(HrState.Connecting)
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.i(TAG, "GATT disconnected (status=$status)")
                    updateState(HrState.Disconnected)
                    gatt.close()
                    this@BleConnectionService.gatt = null
                    scheduleConnect(immediate = false)
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                Log.e(TAG, "Service discovery failed: status=$status")
                return
            }
            val hrChar = gatt.getService(HR_SERVICE_UUID)
                ?.getCharacteristic(HR_MEASUREMENT_UUID)
            if (hrChar == null) {
                Log.e(TAG, "HR characteristic not found")
                return
            }
            val ok = gatt.setCharacteristicNotification(hrChar, true)
            Log.i(TAG, "setCharacteristicNotification=$ok")
            val cccd = hrChar.getDescriptor(CCCD_UUID)
            if (cccd != null) {
                val result = gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                Log.i(TAG, "writeDescriptor CCCD result=$result")
            } else {
                Log.e(TAG, "CCCD descriptor not found")
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            Log.i(TAG, "onDescriptorWrite uuid=${descriptor.uuid} status=$status")
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (characteristic.uuid == HR_MEASUREMENT_UUID && value.isNotEmpty()) {
                val flags = value[0].toInt()
                val hr = if (flags and 0x01 == 0) {
                    if (value.size > 1) value[1].toInt() and 0xFF else return
                } else {
                    if (value.size > 2) {
                        (value[1].toInt() and 0xFF) or ((value[2].toInt() and 0xFF) shl 8)
                    } else return
                }
                Log.i(TAG, "HR: $hr bpm")
                if (hr > 0) updateState(HrState.Connected(hr))
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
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
        startForeground(NOTIFICATION_ID, buildNotification(HrState.Connecting))
        scheduleConnect(immediate = true)
    }

    private fun scheduleConnect(immediate: Boolean) {
        reconnectHandler.removeCallbacksAndMessages(null)
        val delay = if (immediate) 0L else RECONNECT_DELAY_MS
        reconnectHandler.postDelayed(::attemptConnect, delay)
    }

    private fun attemptConnect() {
        val device = findBondedH10()
        if (device == null) {
            Log.i(TAG, "No bonded Polar H10 found, retrying in ${RECONNECT_DELAY_MS}ms")
            updateState(HrState.Disconnected)
            reconnectHandler.postDelayed(::attemptConnect, RECONNECT_DELAY_MS)
            return
        }
        Log.i(TAG, "Connecting to ${device.name} [${device.address}]")
        updateState(HrState.Connecting)
        gatt?.close()
        gatt = device.connectGatt(this, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    private fun findBondedH10(): BluetoothDevice? {
        return try {
            val adapter = getSystemService(BluetoothManager::class.java).adapter ?: return null
            adapter.bondedDevices.firstOrNull { it.name?.startsWith("Polar H10") == true }
        } catch (e: SecurityException) {
            Log.e(TAG, "Missing BLUETOOTH_CONNECT permission", e)
            null
        }
    }

    private fun updateState(state: HrState) {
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
        mediaSession.isActive = false
        mediaSession.release()
        reconnectHandler.removeCallbacksAndMessages(null)
        gatt?.close()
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

        private val HR_SERVICE_UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        private val HR_MEASUREMENT_UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        private val CCCD_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
