package org.pulsr

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class SleepTest {
    private val day = LocalDate.of(2026,12,14)
    private val signal = (0L..479L).map { WristMinute(it,if (it in 30..449) 56.0 else 72.0,"a") }
    @Test fun dateAndDst() {
        assertEquals("MON, DEC, 14 - v0.8.1",versionDate(day,"0.8.1-dev"))
        val bounds = overnightBounds(LocalDate.of(2026,3,29),ZoneId.of("Europe/Berlin"))
        assertEquals(17L,Duration.between(bounds.first,bounds.second).toHours())
    }

    @Test fun noSleepFromMissingEdgesOrFlatTrace() {
        assertNull(sleepWindow(emptyList()))
        assertNull(sleepWindow(signal.take(450)))
        assertNull(sleepWindow(signal.map { it.copy(pulse=61.0) }))
        assertNull(sleepWindow(signal.filterNot { it.minute in 150..250 }))
        assertNull(sleepWindow(signal.map { if (it.minute > 200) it.copy(session="b") else it }))
        val detected = sleepWindow(signal.filterNot { it.minute in 131..133 })!!
        assertEquals(417,detected.minutes.size)
        assertEquals(56,detected.rest)
    }

    @Test fun successiveDifferencesAndEvenMedian() {
        assertNull(rmssd(listOf(810.0)))
        assertNull(rmssd(listOf(810.0,Double.NaN)))
        assertEquals(kotlin.math.sqrt(2500.0),rmssd(listOf(800.0,810.0,880.0))!!,.00001)
        assertNull(OvernightHrv(3,emptyList()).median)
        assertEquals(25.0,OvernightHrv(5,listOf(40.0,10.0,20.0,30.0)).median!!,.001)
    }

    @Test fun intervalsAndBaselinesAreSeparate() {
        val rr = List(300) { if (it%2==0) 950.0 else 1050.0 }
        assertEquals(50,rrSpread(rr))
        assertNull(rrSpread(rr.take(90)))
        assertNull(rrSpread(rr.drop(1)+1700.0))
        val auto = AutoNight(sleepWindow(signal),480,50).night()!!
        assertNull(auto.sdnn)
        val old = (1L..7).associate { day.minusDays(it) to Night(460,40,60) }
        assertNull(morning(day,old+(day to auto)).recovery)
        val result = morning(day,(0L..3).associate { day.minusDays(it) to auto })
        assertNotNull(result.recovery)
        assertEquals(3,result.nights)
    }
}
