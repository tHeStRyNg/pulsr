package org.pulsr

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import kotlin.math.exp

class ScoresTest {
    private val date = LocalDate.of(2026, 1, 1)
    @Test fun missingAndPrior() {
        assertNull(morning(date, emptyMap()).recovery)
        val m = morning(date, mapOf(date to Night(null,45,60)))
        assertEquals(58.66176, m.recovery!!, .0001)
        assertNull(m.sleep)
    }
    @Test fun calendarAndDebt() {
        val nights = (1L..31L).associate { date.minusDays(it) to Night(180,45,60) }
        val m = morning(date, nights + (date to Night(555,null,null)))
        assertEquals(30,m.nights)
        assertEquals(555.0,m.need,.001)
        assertEquals(91.0,m.sleep!!,.001)
        assertNull(m.recovery)
    }
    @Test fun minutesAndDropouts() {
        val session = Session()
        repeat(60) { repeat(5) { _ -> session.add(Point(it.toLong(),120)) } }
        assertTrue(session.averages().isEmpty())
        session.add(Point(60, 240))
        session.add(Point(600, 80))
        assertEquals(listOf(120.0), session.averages())
        assertEquals(1, session.trace().size)
        val result = load(session.averages(),60,180,false)!!
        assertEquals(21 * (1-exp(-.32*exp(.96)/125)),result.strain,1e-8)
        assertEquals(1,result.zones[2])
    }
    @Test fun guardAndThreshold() {
        assertNull(load(emptyList(),60,180,false))
        assertNull(load(listOf(80.0),100,100,true))
        assertEquals(0.0, load(listOf(89.0),60,180,true)!!.strain,0.0)
        assertTrue(load(listOf(90.0),60,180,true)!!.strain > 0)
    }
}
