package org.pulsr

import org.junit.Test
import org.junit.Assert.*
import java.util.UUID
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

class SyncTrialTest {
    private val response = UUID.fromString("fd4b0003-cce1-4033-93ce-002d5875f58a")
    private fun commandReply(opcode: Int, sequence: Int, status: Int): ByteArray {
        val b = ByteArray(20)
        b[0] = 0xaa.toByte(); b[1] = 1; b[2] = 12; b[4] = 1
        val h = headerCrc(b,0)
        b[6] = h.toByte(); b[7] = (h ushr 8).toByte()
        b[8] = 36; b[9] = 5; b[10] = opcode.toByte()
        b[11] = sequence.toByte(); b[12] = status.toByte()
        ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).putInt(16,
            CRC32().apply { update(b,8,8) }.value.toInt())
        return b
    }

    @Test fun exactOrderAndOnlyTwoCommands() {
        val run = SyncTrial(0,response,1730000000)
        assertNull(run.historyRequest(0))
        val sync = run.syncRequest(0)!!
        assertTrue(formatOneValid(sync))
        assertArrayEquals(byteArrayOf(35,3,96,0),sync.copyOfRange(8,12))
        assertNull(run.syncRequest(1))
        assertNull(run.historyRequest(1000))
        assertTrue(run.syncWritten(0,100))
        assertNull(run.historyRequest(599))
        val hist = run.historyRequest(600)!!
        assertTrue(formatOneValid(hist))
        assertArrayEquals(byteArrayOf(35,4,22,0),hist.copyOfRange(8,12))
        assertNull(run.historyRequest(601))
        assertTrue(run.historyWritten(0,700))
        assertFalse(run.expired(29999))
        assertTrue(run.expired(30000))
        assertNull(run.historyRequest(30001))
    }

    @Test fun refusalAndWriteFailureNeverSendHistory() {
        val denied = SyncTrial(0,response,1730000000)
        denied.syncRequest(0)
        denied.receive(response,commandReply(96,3,4),200)
        assertTrue(denied.report().contains("refused = true"))
        assertNull(denied.historyRequest(1000))
        val writeFailed = SyncTrial(0,response,1730000000)
        writeFailed.syncRequest(0)
        assertFalse(writeFailed.syncWritten(5,100))
        assertNull(writeFailed.historyRequest(1000))
    }

    @Test fun splitSyncReplyAndAcceptedHistoryResponse() {
        val run = SyncTrial(0,response,1730000000)
        run.syncRequest(0)
        val accepted = commandReply(96,3,1)
        run.receive(response,accepted.copyOf(7),200)
        run.receive(response,accepted.copyOfRange(7,accepted.size),210)
        assertTrue(run.report().contains("WHOOP accepted = true"))
        assertTrue(run.syncWritten(0,240))
        assertNotNull(run.historyRequest(740))
        assertTrue(run.historyWritten(0,750))
        run.receive(response,commandReply(22,4,1),800)
        assertTrue(run.report().contains("acceptance seen = true"))
    }

    @Test fun timeLimitEvenIfOnlySyncWritten() {
        val run = SyncTrial(0,response,1730000000)
        run.syncRequest(0)
        assertTrue(run.syncWritten(0,500))
        assertTrue(run.expired(30000))
        assertNull(run.historyRequest(31000))
    }
}
