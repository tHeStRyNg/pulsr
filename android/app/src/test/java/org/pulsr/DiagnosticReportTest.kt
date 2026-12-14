package org.pulsr

import org.junit.Assert.*
import org.junit.Test

class DiagnosticReportTest {
    @Test fun stalePreviewAndMultipleRetries() {
        val clock = RangeTiming()
        clock.snapshot(100, false)
        assertNull(clock.priorGapMs)
        clock.released(200)
        clock.released(300)
        clock.connected(600)
        clock.released(700)
        clock.connected(800)
        clock.snapshot(1100, true)
        assertEquals(500L,clock.priorGapMs)
        assertEquals(300L,clock.age(1400))
        assertEquals(500L,clock.age(1600))
        val report = diagnosticReport(null,0,0,0,ProbeView("ok",RangeReply.Summary(100,10)),
            StorageChange(1,1,true,false), null,clock.age(1600),clock.priorGapMs)
        assertTrue(report.contains("age at preview (ms) = 500"))
        assertTrue(report.contains("downtime between probes (ms) = 500"))
        clock.clear()
        assertNull(clock.priorGapMs)
        assertNull(clock.age(1800))
    }

    @Test fun redactedSnapshot() {
        val coverage = Coverage(listOf(Hour(1234567, 41, 101, 109, 106, 20, 1234608)),
            listOf(ReceptionGap(1234567, 1234667)))
        val report = diagnosticReport("private-id", 3, 1, 500, ProbeView("private-id"), null, coverage)
        listOf("private-id","1234567","101","109","106").forEach { assertFalse(report.contains(it)) }
        assertTrue(report.contains("Seconds with RR = 20"))
        assertTrue(report.contains("Longest internal gap (s) = 100"))
    }

    @Test fun rateOnlyForMeaningfulComparisons() {
        val result = ProbeView("ok", RangeReply.Summary(900, 200))
        fun render(seconds: Long, delta: Long) = diagnosticReport("50.44.1.0",0,0,0,result,
            StorageChange(seconds,delta,true,false),null)
        assertTrue(render(10,11).contains("1.1000"))
        assertFalse(render(0,11).contains("per second"))
        assertFalse(render(5,-2).contains("per second"))
        assertTrue(render(10,11).contains("Coverage unavailable"))
    }

    @Test fun countsOnlyStreamsRecoveredAfterLoss() {
        val stats = RecoveryStats()
        stats.interrupted(1)
        stats.received(100)
        assertEquals(0,stats.count)
        stats.interrupted(120)
        stats.interrupted(150)
        stats.received(500)
        stats.received(600)
        assertEquals(1,stats.count)
        assertEquals(400L,stats.longestMs)
        stats.reset()
        assertEquals(0,stats.count)
        assertEquals(0L,stats.longestMs)
    }
}
