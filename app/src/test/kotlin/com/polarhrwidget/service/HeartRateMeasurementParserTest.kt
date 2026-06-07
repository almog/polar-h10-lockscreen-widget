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
}
