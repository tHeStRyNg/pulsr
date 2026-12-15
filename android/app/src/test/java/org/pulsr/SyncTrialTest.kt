package org.pulsr

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.zip.CRC32
import org.junit.Assert.*
import org.junit.Test

class SyncTrialTest {
    private val response = UUID.fromString("fd4b0003-cce1-4033-93ce-002d5875f58a")
    private val other = UUID.fromString("fd4b0004-cce1-4033-93ce-002d5875f58a")

    private fun reply(opcode: Int, sequence: Int, resultCode: Int): ByteArray {
        val b = ByteArray(20)
        val out = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN)
        out.put(0xaa.toByte()).put(1).putShort(12).put(0).put(1)
        out.putShort(headerCrc(b, 0).toShort())
        out.put(36).put(5).put(opcode.toByte()).put(sequence.toByte()).put(resultCode.toByte())
        out.putInt(16, CRC32().apply { update(b, 8, 8) }.value.toInt())
        assertTrue(formatOneValid(b))
        return b
    }

    @Test fun successBeforeWriteCallbackIsNotDiscarded() {
        val s = SyncTrial(0, response, 1730000000)
        val packet = s.syncRequest(0)!!
        assertTrue(formatOneValid(packet))
        assertArrayEquals(byteArrayOf(35,3,96,0),packet.copyOfRange(8,12))
        s.receive(response,reply(96,3,1),20)
        assertFalse(s.canSendHistory(1000))
        assertTrue(s.report().contains("WHOOP reply preceded GATT callback = true"))
        assertTrue(s.syncWritten(0,100))
        assertFalse(s.canSendHistory(599))
        val history = s.historyRequest(600)!!
        assertTrue(formatOneValid(history))
        assertArrayEquals(byteArrayOf(35,4,22,0),history.copyOfRange(8,12))
        assertNull(s.historyRequest(601))
        assertTrue(s.historyWritten(0,700))
        assertTrue(s.report().contains("History 22 queued = true · GATT write callback = success"))
    }

    @Test fun AndroidWriteSuccessAloneNeverStartsHistory() {
        val s = SyncTrial(0,response,1730000000)
        s.syncRequest(0)
        assertTrue(s.syncWritten(0,100))
        assertNull(s.historyRequest(1000))
        assertTrue(s.expired(30000))
        assertNull(s.historyRequest(30001))
    }

    @Test fun pendingRequiresExplicitSuccess() {
        val s = SyncTrial(0,response,1730000000)
        s.syncRequest(0)
        assertTrue(s.syncWritten(0,100))
        s.receive(response,reply(96,3,2),200)
        assertFalse(s.canSendHistory(1000))
        s.receive(response,reply(96,3,1),1100)
        assertTrue(s.canSendHistory(1100))
        assertNotNull(s.historyRequest(1100))
        assertTrue(s.report().contains("pending replies = 1"))
    }

    @Test fun refusalReportsNumericResultBeforeWriteCallback() {
        for (code in listOf(0,3,254)) {
            val s = SyncTrial(0,response,1730000000)
            s.syncRequest(0)
            s.receive(response,reply(96,3,code),200)
            assertNotNull(s.reason)
            assertTrue(s.report().contains("0x%02X".format(code)))
            assertTrue(s.report().contains("GATT write callback = not observed"))
            assertNull(s.historyRequest(1200))
        }
    }

    @Test fun wrongChannelOpcodeSequenceOrChecksumCannotAuthorize() {
        val s = SyncTrial(0,response,1730000000)
        s.syncRequest(0)
        s.syncWritten(0,100)
        s.receive(other,reply(96,3,1),200)
        s.receive(response,reply(22,3,1),300)
        s.receive(response,reply(96,4,1),400)
        val corrupted = reply(96,3,1)
        corrupted[12] = 0
        s.receive(response,corrupted,450)
        assertNull(s.historyRequest(1500))
    }

    @Test fun splitReplyAndFailureCallbackAreHandled() {
        val s = SyncTrial(0,response,1730000000)
        s.syncRequest(0)
        val bytes = reply(96,3,1)
        s.receive(response,bytes.copyOfRange(0,9),20)
        s.receive(response,bytes.copyOfRange(9,20),30)
        assertTrue(s.report().contains("WHOOP 96 result = 0x01 (success)"))
        assertFalse(s.syncWritten(133,50))
        assertNotNull(s.reason)
        assertNull(s.historyRequest(1000))
    }
}
