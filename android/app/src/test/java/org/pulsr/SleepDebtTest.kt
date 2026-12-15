package org.pulsr

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class SleepDebtTest {
    private val monday = LocalDate.of(2026,12,14)
    private fun night(minutes: Int) = Night(minutes,null,null,inferred=true)

    @Test fun fiveShortNightsAndWeekendRepayment() {
        val nights = (0L..4L).associate { monday.plusDays(it) to night(405) } +
            (monday.plusDays(5) to night(585)) + (monday.plusDays(6) to night(525))
        val result = sleepDebt(monday.plusDays(6),nights)
        assertEquals(listOf(60,120,180,240,300,180,120),result.days.map { it.balance })
        assertEquals(300,result.shortfall)
        assertEquals(180,result.repaid)
        assertEquals(120,result.balance)
        assertNull(sleepDebt(monday.plusDays(7),nights).balance)
    }

    @Test fun mondayExcludesSundayAndFutureNights() {
        val nights = (-1L..6L).associate { monday.plusDays(it) to night(405) }
        val week = sleepDebt(monday,nights)
        assertEquals(1,week.observed)
        assertEquals(60,week.balance)
        assertTrue(week.days.drop(1).all { it.balance == null && it.change == null })
    }

    @Test fun noAdvanceCreditOrNegativeDebt() {
        val nights = mapOf(monday to night(600), monday.plusDays(1) to night(405), monday.plusDays(2) to night(600))
        assertEquals(60,sleepDebt(monday.plusDays(1),nights).balance)
        val result = sleepDebt(monday.plusDays(2),nights)
        assertEquals(0,result.balance)
        assertEquals(60,result.repaid)
    }

    @Test fun missingDataAndCalendarWeek() {
        assertNull(sleepDebt(monday, emptyMap()).balance)
        val nights = mapOf(monday to night(388),monday.minusDays(7) to night(300))
        val result = sleepDebt(monday.plusDays(1),nights)
        assertEquals(2,result.elapsed)
        assertEquals((0L..6L).map { monday.plusDays(it) },result.days.map { it.day })
        assertEquals(1,result.observed)
        assertEquals(77,result.balance)
        assertNull(result.days.last().balance)
        assertNull(sleepDebt(monday.plusDays(7),nights).balance)
    }
}
