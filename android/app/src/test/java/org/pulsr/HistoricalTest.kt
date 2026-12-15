package org.pulsr

import org.junit.Assert.*
import org.junit.Test

class HistoricalTest {
    // Synthetic bytes generated independently with Python struct and zlib.
    private fun bytes(hex: String) = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    private val valid = bytes("aa01740001003fb12f1200feffffff00d2496b000000460284033e030000000000000000800000000000000000000000000000000000000000000000000000ff0000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000578a52e9")
    private val window = 1799999999L..1800000001L

    @Test fun independentArchiveSignalsRequireValidFrames() {
        fun sample(raw: Int, flags: Int): ByteArray {
            val frame = valid.clone()
            val data = java.nio.ByteBuffer.wrap(frame).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            data.putShort(73,raw.toShort())
            frame[22] = 0
            frame[81] = flags.toByte()
            frame[82] = 160.toByte()
            val crc = java.util.zip.CRC32().apply { update(frame,8,112) }
            data.putInt(120,crc.value.toInt())
            return frame
        }
        val good = sample(3265,0x2f)
        val row = archiveFields(good+good,1800000001).single()
        assertNull(row.cardiac)
        assertEquals(32.65,row.temperatureC!!,.001)
        assertEquals(BandState.ASLEEP,row.state)
        assertEquals(160,row.opticalCode)
        val invalid = sample(-5000,0xff)
        assertNull(inspectFields(invalid,window)!!.temperatureC)
        assertNull(inspectFields(invalid,window)!!.state)
        assertTrue(archiveFields(good+invalid,1800000001).isEmpty())
        good[73] = 0
        assertNull(inspectFields(good,window))
    }

    @Test fun motionUsesBothBytesAndSkipsInvalidTransitions() {
        val sample = valid.clone()
        sample[57] = 0xfe.toByte()
        sample[58] = 1
        val crc = java.util.zip.CRC32().apply { update(sample,8,112) }
        java.nio.ByteBuffer.wrap(sample).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(120,crc.value.toInt())
        val row = inspectHistory(sample,window)!!
        assertEquals(510,row.motionCounter)
        fun at(t: Long,n: Int) = row.copy(epochSecond=t,motionCounter=n)
        val zone = java.time.ZoneOffset.UTC
        assertTrue(motionChanges(listOf(at(0,1),at(2,3),at(3,0),at(4,99)),zone).isEmpty())
        assertTrue(motionChanges(listOf(at(86399,1),at(86400,2)),zone).isEmpty())
        assertEquals(0,motionChanges(listOf(at(0,1),at(1,1)),zone).values.single())
        assertEquals(3,motionChanges(listOf(at(0,510),at(1,512),at(2,513)),zone).values.single())
    }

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
