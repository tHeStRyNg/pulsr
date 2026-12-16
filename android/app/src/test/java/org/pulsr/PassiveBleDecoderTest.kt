package org.pulsr

import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.zip.CRC32

class PassiveBleDecoderTest {
    private val replies = UUID.fromString("fd4b0003-cce1-4033-93ce-002d5875f58a")
    private val events = UUID.fromString("fd4b0004-cce1-4033-93ce-002d5875f58a")
    private val data = UUID.fromString("fd4b0005-cce1-4033-93ce-002d5875f58a")
    private val heart = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")

    private fun frame(type: Int, sequence: Int, command: Int, extra: Int = 0): ByteArray {
        val b = ByteArray(20)
        val bb = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        bb.put(0xaa.toByte()).put(1).putShort(12).put(0).put(1)
        bb.putShort(headerCrc(b,0).toShort())
        bb.put(type.toByte()).put(sequence.toByte()).put(command.toByte()).put(extra.toByte())
        bb.putInt(16,CRC32().apply { update(b,8,8) }.value.toInt())
        assertTrue(formatOneValid(b))
        return b
    }

    @Test fun screenshotCommand22FrameDecodesCorrectOffsetsAndRedacts() {
        // Real owner-provided 20-byte 0003 screenshot; contains no private biography or device ID.
        val screenshot = "AA010C0001002711242416C4010B000053891F5E"
            .chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        assertTrue(formatOneValid(screenshot))
        val log = PassiveBleDecoder().received(replies,screenshot).joinToString("\n")
        assertTrue(log.contains("type=0x24"))
        assertTrue(log.contains("seq_at_9=0x24"))
        assertTrue(log.contains("cmd_at_10=0x16"))
        assertTrue(log.contains("field11=0xC4"))
        assertTrue(log.contains("field12=0x01"))
        assertTrue(log.contains("crc32=OK"))
        assertFalse(log.contains("53-89-1F-5E"))
    }

    @Test fun fragmentedAndConcatenatedPackets() {
        val d = PassiveBleDecoder()
        val packet = frame(36,1,96,1)
        val a = d.received(replies,packet.copyOfRange(0,6))
        assertTrue(a.none { it.startsWith("FRAME ") })
        val b = d.received(replies,packet.copyOfRange(6,packet.size)+frame(48,2,29))
        assertEquals(2,b.count { it.startsWith("FRAME ") })
        assertTrue(b.any { it.contains("EVENT code_at_10=0x1D") })
    }

    @Test fun corruptChecksumAndInvalidHeaderAreReported() {
        val p = frame(36,2,96)
        p[14] = 99
        val out = PassiveBleDecoder().received(replies,p).joinToString("\n")
        assertTrue(out.contains("crc32=BAD"))
        assertTrue(out.contains("skipped_invalid_header_bytes"))
    }

    @Test fun validHistoryRecordIdentifiedButBiometricsNotExported() {
        val rows = PassiveBleDecoder().received(data,frame(47,18,0x32)).joinToString("\n")
        assertTrue(rows.contains("HISTORY_RECORD"))
        assertTrue(rows.contains("body=REDACTED"))
        assertFalse(rows.contains("0x32"))
    }

    @Test fun otherChannelsAndHeartRateNeverExposeRawBytes() {
        val d = PassiveBleDecoder()
        val b = byteArrayOf(0x16,0x7f,0x70,0x50)
        val hr = d.received(heart,b).joinToString("\n")
        assertTrue(hr.contains("payload=REDACTED"))
        assertFalse(hr.contains("127"))
        assertTrue(d.received(UUID.randomUUID(),b).isEmpty())
    }

    @Test fun excessiveNotificationIsRejectedWithoutBufferGrowth() {
        val d = PassiveBleDecoder()
        val x = d.received(events,ByteArray(4097))
        assertTrue(x.any { it.contains("excessive_notification_size") })
        assertTrue(d.received(events,frame(48,2,29)).any { it.contains("EVENT") })
    }
}
