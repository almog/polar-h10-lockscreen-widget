package com.polarhrwidget.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HeartRateRepository {
    private val _hrState = MutableStateFlow<HrState>(HrState.Disconnected)
    val hrState: StateFlow<HrState> = _hrState.asStateFlow()

    fun emit(state: HrState) {
        _hrState.value = state
    }
}
