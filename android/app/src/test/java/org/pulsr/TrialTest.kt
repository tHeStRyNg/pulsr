package org.pulsr

import java.util.UUID
import java.util.zip.CRC32
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Test
import org.junit.Assert.*

class TrialTest {
    private val channel = UUID.randomUUID()
    private fun frame(type: Int, marker: Int = 0): ByteArray {
        val data = ByteArray(20)
        val b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        b.put(0xaa.toByte()).put(1).putShort(12).put(0).put(1)
        b.putShort(headerCrc(data,0).toShort())
        b.put(type.toByte()).put(18).put(marker.toByte())
        b.putInt(16, CRC32().apply { update(data,8,8) }.value.toInt())
        return data
    }

    @Test fun firstEndStopsEvenWithinOneNotification() {
        val t = Trial(0)
        val cmd = t.request(5)!!
        assertTrue(formatOneValid(cmd))
        assertArrayEquals(byteArrayOf(35,3,22,0),cmd.copyOfRange(8,12))
        assertNull(t.request(6))
        val bytes = frame(49,1)+frame(47)+frame(49,2)+frame(47)
        t.receive(channel,bytes.copyOf(7),10)
        t.receive(channel,bytes.copyOfRange(7,bytes.size),20)
        assertEquals("Chunk end",t.reason)
        assertArrayEquals(frame(47),t.archive())
        assertTrue(t.candidates().isEmpty())
    }

    @Test fun acceptedCommandWithoutStartTimesOutWithoutRecords() {
        // Synthetic response matching the reported outcome. No physical bytes were exported.
        val response = frame(36,22)
        response[11] = 3
        response[12] = 1
        ByteBuffer.wrap(response).order(ByteOrder.LITTLE_ENDIAN).putInt(16,
            CRC32().apply { update(response,8,8) }.value.toInt())
        val trial = Trial(100)
        assertNotNull(trial.request(200))
        trial.receive(channel,response,250)
        assertFalse(trial.expired(15099))
        assertTrue(trial.expired(15100))
        trial.receive(channel,frame(49,1)+frame(47),15101)
        assertEquals("Time limit",trial.reason)
        assertTrue(trial.report().contains("acceptance seen = true · start seen = false"))
        assertTrue(trial.report().contains("Bytes received = 20 · record frames = 0"))
        assertTrue(trial.archive().isEmpty())
        assertTrue(trial.candidates().isEmpty())
        assertNull(trial.request(15102))
    }

    @Test fun limitsAndCorruption() {
        val t = Trial(0)
        assertNull(t.request(15000))
        assertEquals("Time limit",t.reason)
        val big = Trial(0)
        big.request(0)
        big.receive(channel,ByteArray(65537),1)
        assertEquals("Byte limit",big.reason)
        val corrupt = Trial(0)
        corrupt.request(0)
        corrupt.receive(channel,frame(49,1).also { it[13] = 1 },5)
        assertEquals("Invalid checksum",corrupt.reason)
        assertTrue(corrupt.archive().isEmpty())
    }
}
