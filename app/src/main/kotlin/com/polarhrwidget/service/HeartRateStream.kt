package com.polarhrwidget.service

import com.polarhrwidget.data.HrState

/** Tracks the one connection allowed to publish readings and its outstanding timeout. */
internal class HeartRateStream<Connection : Any>(
    private val postDelayed: (Runnable, Long) -> Unit,
    private val cancel: (Runnable) -> Unit,
    private val onTimeout: (Connection) -> Unit
) {
    var current: Connection? = null
        private set

    private val timeout = Runnable { current?.let(onTimeout) }

    fun start(connection: Connection) {
        current = connection
        resetTimeout(CONNECTION_TIMEOUT_MS)
    }

    fun stop() {
        current = null
        cancel(timeout)
    }

    /** Ignore callbacks for closed connections. Invalid samples clear the display without extending the timeout. */
    fun measurement(connection: Connection, value: ByteArray): HrState? {
        if (connection !== current) return null
        val bpm = HeartRateMeasurementParser.parseBpm(value) ?: return HrState.NoSignal
        // A steady BPM is still a fresh reading, even when the UI doesn't change.
        resetTimeout(MEASUREMENT_TIMEOUT_MS)
        return HrState.Connected(bpm)
    }

    private fun resetTimeout(delayMs: Long) {
        cancel(timeout)
        postDelayed(timeout, delayMs)
    }

    private companion object {
        const val CONNECTION_TIMEOUT_MS = 20_000L
        const val MEASUREMENT_TIMEOUT_MS = 5_000L
    }
}
