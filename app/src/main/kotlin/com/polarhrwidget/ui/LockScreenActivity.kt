package com.polarhrwidget.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polarhrwidget.HrApplication
import com.polarhrwidget.data.HrState

class LockScreenActivity : ComponentActivity() {

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF, Intent.ACTION_USER_PRESENT -> finish()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setShowWhenLocked(true)
        setTurnScreenOn(false)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenOffReceiver, filter, RECEIVER_NOT_EXPORTED)

        val repository = (application as HrApplication).repository

        setContent {
            val state by repository.hrState.collectAsState()

            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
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
                                fontSize = 120.sp,
                                fontWeight = FontWeight.Thin
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "BPM",
                                color = Color.Gray,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Light
                            )
                        }
                        HrState.Connecting -> Text(
                            text = "Connecting...",
                            color = Color.Gray,
                            fontSize = 20.sp
                        )
                        HrState.Disconnected -> Text(
                            text = "Disconnected",
                            color = Color.Gray,
                            fontSize = 20.sp
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        unregisterReceiver(screenOffReceiver)
        super.onDestroy()
    }
}
