package org.pulsr

import android.bluetooth.BluetoothDevice
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID
import java.util.zip.CRC32
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ChannelMonitorTest {
    private val data = UUID.fromString("fd4b0005-cce1-4033-93ce-002d5875f58a")
    private val hr = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
    private fun packet(type: Int): ByteArray {
        val frame = ByteArray(20)
        val b = ByteBuffer.wrap(frame).order(ByteOrder.LITTLE_ENDIAN)
        b.put(0xaa.toByte()).put(1).putShort(12).put(0).put(1)
        b.putShort(headerCrc(frame,0).toShort())
        b.put(type.toByte()).put(18).put(34)
        b.putInt(16,CRC32().apply { update(frame,8,8) }.value.toInt())
        return frame
    }

    @Test fun separateChannelsAndValidateBeforeClassification() {
        val stats = LinkStats()
        stats.connected(5000)
        stats.callback(responseId,true,0,5020)
        val frame = packet(47)
        stats.notification(data,frame.copyOf(10),5040)
        stats.notification(responseId,frame.copyOfRange(10,20),5050)
        assertFalse(stats.summary().contains("history R18"))
        stats.notification(data,frame.copyOfRange(10,20),5060)
        stats.notification(responseId,packet(36)+packet(36),5080)
        frame[15] = 5
        stats.notification(data,frame,5090)
        val report = stats.summary()
        assertTrue(report.contains("+20 ms · 0003 CCCD · GATT 0"))
        assertTrue(report.contains("0005 history R18 × 1"))
        assertTrue(report.contains("0003 range reply × 2"))
        assertFalse(LinkStats().summary().contains("range reply"))
    }

    @Test fun countsWithoutPersonalReadingsOrRawPayload() {
        val stats = LinkStats()
        stats.connected(10)
        stats.notification(hr,byteArrayOf(0,93),200)
        stats.notification(hr,byteArrayOf(16,93,0,4),1200)
        stats.notification(hr,byteArrayOf(16),2400)
        stats.notification(data,"secret text".toByteArray(),2500)
        val report = stats.summary()
        for (label in listOf("HR only","HR with RR","rejected")) assertTrue(report.contains("2A37 $label × 1"))
        assertTrue(report.contains("gap · 1200 ms"))
        assertFalse(report.contains("secret text"))
        assertFalse(report.contains("93"))
    }

    @Test fun timelineBoundedAndUnknownEncryptionNeverInferredFromBond() {
        val stats = LinkStats()
        stats.connected(0)
        repeat(50) { stats.callback(responseId,true,0,it.toLong()) }
        assertEquals(24,stats.summary().lines().count { it.startsWith("+") })
        assertEquals("bonded",bondLabel(BluetoothDevice.BOND_BONDED))
        assertEquals("unknown",encryptionLabel(null))
        assertEquals("AES reported",encryptionLabel(BluetoothDevice.ENCRYPTION_ALGORITHM_AES))
    }
}
