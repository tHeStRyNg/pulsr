package org.pulsr

import org.junit.Assert.*
import org.junit.Test

class FrameReaderTest {
    // Independent synthetic responses. No actual wearable identifiers or readings.
    private fun hex(s: String) = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    private val summary = hex("aa014c00010032d12463220701010000000000000000000000000000000000000000900100002a000000000000000000000000000000000000000000000000000000000000000000000000000000000086617781")
    private val waiting = hex("aa010c000100271124632207020000001b550df0")

    @Test fun everyFragmentBoundaryAndCoalescedReplies() {
        val bytes = waiting + summary
        for (split in 0..bytes.size) {
            val reader = FrameReader()
            val frames = reader.feed(bytes.copyOf(split)) + reader.feed(bytes.copyOfRange(split,bytes.size))
            assertEquals(2,frames.size)
            assertEquals(RangeReply.Waiting,rangeReply(frames[0],7))
            assertEquals(RangeReply.Summary(400,42),rangeReply(frames[1],7))
        }
    }

    @Test fun resyncAndDisconnect() {
        val reader = FrameReader()
        val bad = summary.clone().also { it[26] = 3 }
        val frames = (byteArrayOf(0,1,2) + bad + summary).flatMap { reader.feed(byteArrayOf(it)) }
        assertArrayEquals(summary,frames.single())
        reader.feed(summary.copyOf(22))
        reader.reset()
        assertTrue(reader.feed(summary.copyOfRange(22,summary.size)).isEmpty())
        assertTrue(reader.feed(ByteArray(4097)).isEmpty())
        assertArrayEquals(summary,reader.feed(summary).single())
    }

    @Test fun matchOriginAndRejectInvalidLayouts() {
        assertNull(rangeReply(summary,99))
        assertNull(rangeReply(summary.copyOf(80),7))
        assertEquals(RangeReply.Refused(3),rangeReply(hex("aa010c000100271124632207030000007e32b148"),7))
        assertEquals(RangeReply.UnknownLayout,rangeReply(hex("aa014c00010032d12463220701020000000000000000000000000000000000000000900100002a00000000000000000000000000000000000000000000000000000000000000000000000000000000002f4bc4cd"),7))
        assertEquals(RangeReply.UnknownLayout,rangeReply(hex("aa014c00010032d12463220701010000000000000000000000000000000000000000000000002a0000000000000000000000000000000000000000000000000000000000000000000000000000000000d8fd77e2"),7))
        assertEquals(RangeReply.Summary(400,0),rangeReply(hex("aa014c00010032d124632207010100000000000000000000000000000000000000009001000000000000000000000000000000000000000000000000000000000000000000000000000000000000000070888237"),7))
    }
}
