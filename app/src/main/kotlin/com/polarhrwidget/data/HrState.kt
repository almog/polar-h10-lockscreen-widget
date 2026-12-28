package com.polarhrwidget.data

sealed interface HrState {
    data object Stopped : HrState
    data object Connecting : HrState
    data class Connected(val bpm: Int) : HrState
    data object NoSignal : HrState
    data object Disconnected : HrState
}
