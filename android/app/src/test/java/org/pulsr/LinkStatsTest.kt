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

    @Test fun cccdStatusTracksOnlyActualOperations() {
        val link = LinkStats()
        link.connected(1000)
        link.discovered(responseId,16,true)
        val data = UUID.fromString("fd4b0005-cce1-4033-93ce-002d5875f58a")
        link.discovered(data,16,true)
        assertTrue(link.summary().contains("0003 · not requested by EPOCH"))
        assertTrue(link.summary().contains("0005 · not requested by EPOCH"))
        link.notificationRequest(responseId,true,true)
        assertTrue(link.summary().contains("0003 · enable queued · awaiting GATT callback"))
        link.callback(responseId,true,0,1020)
        assertTrue(link.summary().contains("0003 · enabled confirmed"))
        link.notificationRequest(responseId,false,true)
        link.callback(responseId,true,0,1050)
        assertTrue(link.summary().contains("0003 · disabled confirmed"))
        assertTrue(link.summary().contains("0005 · not requested by EPOCH"))
    }

    @Test fun failedOrUntrackedWritesCannotClaimSubscription() {
        val link = LinkStats()
        link.connected(0)
        link.notificationRequest(responseId,true,false)
        assertTrue(link.summary().contains("0003 · enable not queued by Android"))
        link.notificationRequest(responseId,true,true)
        link.callback(responseId,true,5,20)
        assertTrue(link.summary().contains("0003 · enable failed · GATT 5"))
        assertFalse(link.summary().contains("0003 · enabled confirmed"))
        link.callback(responseId,true,0,25)
        assertTrue(link.summary().contains("0003 · unmatched CCCD callback"))
        link.notificationRequest(responseId,true,true)
        link.callback(responseId,true,0,30)
        link.notificationRequest(responseId,false,true)
        link.callback(responseId,true,7,40)
        assertTrue(link.summary().contains("0003 · disable failed · GATT 7 · previous enabled confirmation"))
    }
}
