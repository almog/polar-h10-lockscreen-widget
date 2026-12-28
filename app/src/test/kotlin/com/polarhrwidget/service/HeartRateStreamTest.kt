package com.polarhrwidget.service

import com.polarhrwidget.data.HrState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class HeartRateStreamTest {
    private val sensor = Any()
    private var now = 0L
    private val timers = mutableMapOf<Runnable, Long>()
    private val expired = mutableListOf<Any>()
    private val stream = HeartRateStream<Any>(
        postDelayed = { task, delay ->
            check(task !in timers)
            timers[task] = now + delay
        },
        cancel = { timers.remove(it) },
        onTimeout = { expired.add(it) }
    )

    private fun advanceBy(ms: Long) {
        now += ms
        for (timer in timers.filterValues { it <= now }.keys) {
            timers.remove(timer)
            timer.run()
        }
    }

    @Test
    fun timesOutIfNoValidReadingArrives() {
        stream.start(sensor)
        advanceBy(19_999)
        assertEquals(HrState.NoSignal, stream.measurement(sensor, byteArrayOf(0, 0)))
        assertEquals(0, expired.size)
        advanceBy(1)
        assertSame(sensor, expired.single())
    }

    @Test
    fun steadyHeartRateRenewsTimeoutUntilReadingsStop() {
        stream.start(sensor)
        repeat(30) {
            advanceBy(1_000)
            assertEquals(HrState.Connected(84), stream.measurement(sensor, byteArrayOf(6, 84)))
        }
        advanceBy(4_999)
        assertEquals(0, expired.size)
        advanceBy(1)
        assertSame(sensor, expired.single())
    }

    @Test
    fun badSamplesClearTheReadingWithoutPostponingRecovery() {
        stream.start(sensor)
        stream.measurement(sensor, byteArrayOf(6, 84))
        advanceBy(2_000)
        assertEquals(HrState.NoSignal, stream.measurement(sensor, byteArrayOf(4, 96)))
        advanceBy(2_000)
        assertEquals(HrState.NoSignal, stream.measurement(sensor, byteArrayOf(0, 0)))
        advanceBy(1_000)
        assertSame(sensor, expired.single())
    }

    @Test
    fun recoveredContactResumesTheStream() {
        stream.start(sensor)
        stream.measurement(sensor, byteArrayOf(6, 84))
        stream.measurement(sensor, byteArrayOf(4, 84))
        advanceBy(4_000)
        assertEquals(HrState.Connected(84), stream.measurement(sensor, byteArrayOf(6, 84)))
        advanceBy(1_000)
        assertEquals(0, expired.size)
    }

    @Test
    fun stopCancelsTheTimerAndRejectsLateReadingsEvenAfterReconnect() {
        stream.start(sensor)
        stream.measurement(sensor, byteArrayOf(6, 84))
        stream.stop()
        assertNull(stream.measurement(sensor, byteArrayOf(6, 88)))
        advanceBy(20_000)
        assertEquals(0, expired.size)

        val replacement = Any()
        stream.start(replacement)
        assertNull(stream.measurement(sensor, byteArrayOf(6, 88)))
        advanceBy(5_000)
        assertEquals(0, expired.size)
        assertEquals(HrState.Connected(70), stream.measurement(replacement, byteArrayOf(6, 70)))
        advanceBy(5_000)
        assertSame(replacement, expired.single())
    }
}
