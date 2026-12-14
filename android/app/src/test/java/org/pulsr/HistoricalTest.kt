package org.pulsr

import org.junit.Assert.*
import org.junit.Test

class HistoricalTest {
    // Synthetic bytes generated independently with Python struct and zlib.
    private fun bytes(hex: String) = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    private val valid = bytes("aa01740001003fb12f1200feffffff00d2496b000000460284033e030000000000000000800000000000000000000000000000000000000000000000000000ff0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000578a52e9")
    private val window = 1799999999L..1800000001L

    @Test fun archivedPreviewRejectsStaleAndDeduplicatesAcrossFragments() {
        val stream = ByteArray(valid.size*10) { valid[it%valid.size] }
        assertEquals(70, trialPreview(stream,1800000001).single().bpm)
        assertTrue(trialPreview(stream,1801000000).isEmpty())
        assertTrue(trialPreview(stream.copyOf(65537),1800000001).isEmpty())
    }

    @Test fun unsignedFieldsAreKeptSeparate() {
        assertEquals(HistoricalCandidate(4294967294L,1800000000L,70,listOf(900,830),128,null),
            inspectHistory(valid,window))
    }

    @Test fun rejectCorruptionUnknownLayoutCountAndWrongClock() {
        for (i in valid.indices) {
            val damaged = valid.clone()
            damaged[i] = (damaged[i].toInt() xor 1).toByte()
            assertNull(inspectHistory(damaged,window))
        }
        assertNull(inspectHistory(valid.copyOf(123),window))
        assertNull(inspectHistory(valid,1L..20L))
        assertNull(inspectHistory(bytes("aa01740001003fb12f1300feffffff00d2496b000000460284033e030000000000000000800000000000000000000000000000000000000000000000000000ff0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000f95aec7f"),window))
        assertNull(inspectHistory(bytes("aa01740001003fb12f1200feffffff00d2496b000000460584033e030000000000000000800000000000000000000000000000000000000000000000000000ff000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000061f72b7a"),window))
    }
}
