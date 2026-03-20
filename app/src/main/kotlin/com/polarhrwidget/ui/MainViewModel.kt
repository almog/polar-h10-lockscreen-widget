package com.polarhrwidget.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.polarhrwidget.HrApplication
import com.polarhrwidget.data.HrState
import kotlinx.coroutines.flow.StateFlow

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val hrState: StateFlow<HrState> = (application as HrApplication).repository.hrState
}
