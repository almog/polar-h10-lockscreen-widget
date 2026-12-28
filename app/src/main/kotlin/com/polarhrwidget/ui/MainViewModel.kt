package com.polarhrwidget.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import com.polarhrwidget.HrApplication
import com.polarhrwidget.data.HrState
import kotlinx.coroutines.flow.StateFlow

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val hrState: StateFlow<HrState> = (application as HrApplication).repository.hrState

    private val preferences = application.getSharedPreferences("display", Context.MODE_PRIVATE)

    var workoutSelected by mutableStateOf(preferences.getBoolean(WORKOUT_SELECTED, false))
        private set
    var keepScreenOn by mutableStateOf(preferences.getBoolean(KEEP_SCREEN_ON, true))
        private set

    fun selectWorkout(selected: Boolean) {
        workoutSelected = selected
        preferences.edit { putBoolean(WORKOUT_SELECTED, selected) }
    }

    fun changeKeepScreenOn(enabled: Boolean) {
        keepScreenOn = enabled
        preferences.edit { putBoolean(KEEP_SCREEN_ON, enabled) }
    }

    private companion object {
        const val WORKOUT_SELECTED = "workout_selected"
        const val KEEP_SCREEN_ON = "keep_screen_on"
    }
}
