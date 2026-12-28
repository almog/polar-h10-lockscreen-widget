package com.polarhrwidget.service

internal object HeartRateMeasurementParser {
    fun parseBpm(value: ByteArray): Int? {
        if (value.size < 2) return null

        val flags = value[0].toInt()
        if (flags and CONTACT_SUPPORTED != 0 && flags and CONTACT_DETECTED == 0) return null

        val bpm = if (flags and FORMAT_UINT16_FLAG == 0) {
            value[1].toInt() and 0xFF
        } else {
            if (value.size < 3) return null
            (value[1].toInt() and 0xFF) or ((value[2].toInt() and 0xFF) shl 8)
        }
        return bpm.takeIf { it > 0 }
    }

    private const val FORMAT_UINT16_FLAG = 0x01
    private const val CONTACT_DETECTED = 0x02
    private const val CONTACT_SUPPORTED = 0x04
}
