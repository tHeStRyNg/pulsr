package org.pulsr

import org.junit.Assert.*
import org.junit.Test

class StorageProbeTest {
    // Independent synthetic fixtures generated with Python struct and zlib.
    private fun hex(s: String) = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    private val hello = hex("aa01740001003fb1245991010101000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000419f08c")
    private val pending = hex("aa01740001003fb1245991010201000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000008d5e5e1d")
    private val denied = hex("aa010c00010027112459910100000000f7f30945")
    private val summary = hex("aa014c00010032d12459220201010100000078030000840300006d03000005000000e80300003d01000000000000000000000000000000000000000000000000000000000000000000000000000000008748819e")
    private val wrong = hex("aa014c00010032d12459222101010100000078030000840300006d03000005000000e80300003d0100000000000000000000000000000000000000000000000000000000000000000000000000000000d6388440")
    private val waiting = hex("aa010c000100271124592202020000007720fe34")
    private val helloWire = hex("aa0108000001e67123019101363e5c8d")
    private val queryWire = hex("aa0108000001e67123022200824df537")

    private val calls = mutableListOf<String>()
    private var view: ProbeView? = null
    private var accept = true
    private val probe = StorageProbe(object: RangePort {
        override fun notifications(enable: Boolean): Boolean {
            calls += if (enable) "enable" else "disable"
            return accept
        }
        override fun send(query: Query): Boolean {
            calls += query.name
            return accept
        }
        override fun detach() { calls += "detach" }
    }) { view = it }

    @Test fun onlyTwoCommandsExistAndMatchWireContract() {
        assertEquals(2,Query.entries.size)
        assertArrayEquals(helloWire,Query.HELLO.packet())
        assertArrayEquals(queryWire,Query.RANGE.packet())
        assertTrue(calls.isEmpty())
    }

    @Test fun callbacksMayFollowRepliesAndOnlyOneQueryIsSent() {
        probe.start()
        probe.start()
        probe.subscribed(0)
        probe.receive(pending + hello)
        assertEquals(listOf("enable","HELLO"),calls)
        probe.written(0)
        probe.receive(hello + wrong + waiting)
        probe.receive(summary.copyOf(12))
        probe.receive(summary.copyOfRange(12,summary.size))
        assertEquals(listOf("enable","HELLO","RANGE"),calls)
        probe.written(0)
        probe.subscribed(0)
        assertEquals(RangeReply.Summary(1000,317,888,900,877,5),view?.summary)
        probe.start()
        probe.receive(summary)
        probe.timeout()
        assertEquals(listOf("enable","HELLO","RANGE","disable","detach"), calls)
    }

    @Test fun deniedHandshakeStopsBeforeRange() {
        probe.start()
        probe.subscribed(0)
        probe.written(0)
        probe.receive(denied)
        probe.subscribed(0)
        assertTrue(view!!.message.contains("refused"))
        assertEquals(listOf("enable","HELLO","disable","detach"),calls)
    }

    @Test fun disconnectedAndLateRepliesCannotTriggerRequests() {
        probe.start()
        probe.subscribed(0)
        probe.written(0)
        probe.disconnect()
        probe.receive(hello)
        probe.written(0)
        probe.start()
        assertEquals(listOf("enable","HELLO"), calls)
    }

    @Test fun timeoutNeverReportsEmptyStorage() {
        probe.start()
        probe.subscribed(0)
        probe.written(0)
        probe.receive(hello)
        probe.written(0)
        probe.receive(waiting)
        probe.timeout()
        probe.subscribed(0)
        assertNull(view!!.summary)
        assertTrue(view!!.message.contains("timed out"))
        assertEquals("detach",calls.last())
    }

    @Test fun failedRegistrationNeverWritesCommands() {
        accept = false
        probe.start()
        probe.subscribed(0)
        assertEquals(listOf("enable","detach"),calls)
    }
}
