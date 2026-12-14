package org.pulsr

import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class LinkStatsTest {
    @Test fun onlyKnownChannelsAndCallbackConfirmations() {
        val link = LinkStats()
        link.connected(70000)
        val unknown = UUID.randomUUID()
        link.discovered(unknown,16,true)
        link.received(unknown,123456,70003)
        link.discovered(responseId,16,true)
        link.received(responseId,20,70012)
        link.requested(true)
        val before = link.summary()
        assertFalse(before.contains(unknown.toString()))
        assertFalse(before.contains("123456"))
        assertTrue(before.contains("MTU = unknown (queued)"))
        assertTrue(before.contains("0003 · notify+CCCD · 1 / 20 / 20 · 12"))
        link.negotiated(247,5)
        assertTrue(link.summary().contains("unknown (callback error 5)"))
        link.negotiated(517,0)
        link.received(responseId,124,71000)
        assertTrue(link.summary().contains("MTU = 517 (reported)"))
        assertTrue(link.summary().contains("2 / 144 / 124 · 12"))
        assertFalse(LinkStats().summary().contains("144"))
    }
}
