package com.polarhrwidget

import android.app.Application
import com.polarhrwidget.data.HeartRateRepository

class HrApplication : Application() {
    val repository = HeartRateRepository()
}
