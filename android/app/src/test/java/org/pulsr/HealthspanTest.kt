package org.pulsr

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class HealthspanTest {
    private val sunday = LocalDate.of(2026,12,13)
    private val adult = AgeProfile(40,null)
    private fun log(n: Int) = (0 until n).associate {
        sunday.minusDays(it.toLong()) to Night(420, 45, 62)
    }

    @Test fun ageGateRollingCountsAndMissingInputs() {
        assertThrows(IllegalArgumentException::class.java) { AgeProfile(17,null) }
        assertNull(healthspan(sunday,log(100),null).age)
        assertNull(healthspan(sunday,log(20),adult).age)
        val first = healthspan(sunday,log(21),adult)
        assertEquals(39.5,first.age!!,.0001)
        assertEquals(9,first.factors.size)
        assertNull(first.pace)
        assertNull(first.factors[Contributor.STEPS]!!.years)
        assertNull(healthspan(sunday.plusDays(11),log(21),adult).age)
    }

    @Test fun cutoffAndProjection() {
        val values = log(210)
        val steady = healthspan(sunday.plusDays(3),values,adult)
        assertEquals(sunday,steady.asOf)
        assertEquals(183,steady.factors.getValue(Contributor.SLEEP).count)
        assertEquals(1.0,steady.pace!!,.001)
        val changed = values.mapValues { (day,n) ->
            if (day > sunday.minusDays(30)) n.copy(resting=95) else n
        }
        assertEquals(3.0,healthspan(sunday,changed,adult).pace!!,.001)
        val midweek = log(20) + (sunday.plusDays(1) to Night(420,45,62))
        assertEquals(sunday.plusDays(1), healthspan(sunday.plusDays(2),midweek,adult).asOf)
    }

    @Test fun thresholdNeedsContinuousTimeAndHasCooldown() {
        val limit = Limit()
        for (i in 0L..29) assertFalse(limit.reached(i,120,120))
        assertFalse(limit.reached(30,119,120))
        for (i in 40L..69) assertFalse(limit.reached(i,120,120))
        assertTrue(limit.reached(70,120,120))
        assertFalse(limit.reached(100,120,120))
        for (i in 101L..969) assertFalse(limit.reached(i,130,120))
        assertTrue(limit.reached(970,120,120))
    }

    @Test fun stressAndCycleAreIndependent() {
        assertNull(stressLevel(emptyList(),60,180))
        assertNull(stressLevel(listOf(Point(1,80)),null,180))
        assertEquals(1.5,stressLevel(listOf(Point(1,65),Point(2,108)),60,180)!!,.001)
        assertEquals(listOf(28L,30L),cycleLengths(listOf(sunday,sunday,sunday.minusDays(30),sunday.minusDays(58))))
    }
}
