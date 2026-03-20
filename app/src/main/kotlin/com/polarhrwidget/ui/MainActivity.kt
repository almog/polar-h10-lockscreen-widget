package com.polarhrwidget.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polarhrwidget.data.HrState
import com.polarhrwidget.service.BleConnectionService

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) startService()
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

                    Button(
                        onClick = { stopService() },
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

    private fun requestPermissionsIfNeeded() {
        val required = listOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.POST_NOTIFICATIONS
        )
        val missing = required.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) startService() else permissionLauncher.launch(missing.toTypedArray())
    }

    private fun startService() {
        startForegroundService(Intent(this, BleConnectionService::class.java))
    }

    private fun stopService() {
        startService(Intent(this, BleConnectionService::class.java).setAction(BleConnectionService.ACTION_STOP))
        finish()
    }
}
