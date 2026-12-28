package com.polarhrwidget.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeartRateMeasurementParserTest {

    @Test
    fun parsesUnsignedEightBitHeartRate() {
        assertEquals(200, HeartRateMeasurementParser.parseBpm(byteArrayOf(0x00, 0xC8.toByte())))
    }

    @Test
    fun parsesLittleEndianSixteenBitHeartRate() {
        assertEquals(300, HeartRateMeasurementParser.parseBpm(byteArrayOf(0x01, 0x2C, 0x01)))
    }

    @Test
    fun rejectsEmptyAndTruncatedMeasurements() {
        assertNull(HeartRateMeasurementParser.parseBpm(byteArrayOf()))
        assertNull(HeartRateMeasurementParser.parseBpm(byteArrayOf(0x00)))
        assertNull(HeartRateMeasurementParser.parseBpm(byteArrayOf(0x01, 0x2C)))
    }

    @Test
    fun rejectsZeroHeartRate() {
        assertNull(HeartRateMeasurementParser.parseBpm(byteArrayOf(0x00, 0x00)))
        assertNull(HeartRateMeasurementParser.parseBpm(byteArrayOf(0x01, 0x00, 0x00)))
    }

    @Test
    fun rejectsLostContactEvenWithPositiveHeartRate() {
        assertNull(HeartRateMeasurementParser.parseBpm(byteArrayOf(0x04, 96)))
        assertNull(HeartRateMeasurementParser.parseBpm(byteArrayOf(0x05, 0x2C, 0x01)))
    }

    @Test
    fun acceptsDetectedContactAndIgnoresUnrelatedFlags() {
        assertEquals(96, HeartRateMeasurementParser.parseBpm(byteArrayOf(0x16, 96, 0x48, 0x02)))
        assertEquals(300, HeartRateMeasurementParser.parseBpm(byteArrayOf(0x07, 0x2C, 0x01)))
        assertEquals(96, HeartRateMeasurementParser.parseBpm(byteArrayOf(0x02, 96)))
    }
}
