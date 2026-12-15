package org.pulsr

import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class BreathingTest {
    private fun signal(rate: Int, skip: Int = -1, second: Int = 0): Double? {
        val minute = BreathingMinute()
        var time = 0.0
        repeat(75) { i ->
            val rr = 800 + 40*sin(2*PI*rate*time/60000) + 40*sin(2*PI*second*time/60000)
            time += rr
            if (i != skip) minute.packet(time.roundToLong(),listOf(rr))
        }
        return minute.rate()
    }
    @Test fun recoversRegularModulationOnly() {
        for (rate in listOf(9,12,15,19,24)) assertEquals(rate.toDouble(),signal(rate)!!,.01)
        assertNull(signal(0))
        assertNull(signal(15,skip=30))
        assertNull(signal(12,second=21))
        assertNull(BreathingMinute().rate())
    }
    @Test fun minimumCoverageAndMedian() {
        val rates = List(5) { 12.0 } + List(5) { 15.0 }
        assertNull(BreathingSummary(101,rates).median)
        assertNull(BreathingSummary(90,rates.drop(1)).median)
        assertEquals(13.5,BreathingSummary(100,rates).median!!,.001)
    }
}
