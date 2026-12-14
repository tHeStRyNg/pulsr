package org.pulsr

import org.junit.Assert.*
import org.junit.Test

class ReplayTest {
    @Test fun preserveConflictsAndRejectAmbiguity() {
        val item = HistoricalCandidate(1,100,70,emptyList(),0,null)
        val records = listOf(item,item,item.copy(index=2,epochSecond=101),
            item.copy(index=3,epochSecond=102),item.copy(index=4,epochSecond=103),
            item.copy(index=4,epochSecond=104),item.copy(index=5,epochSecond=105),
            item.copy(index=6,epochSecond=105),item.copy(index=7,epochSecond=200))
        val live = listOf(Point(100,70),Point(101,90))
        assertEquals(ReplayAudit(1,4,1,1,1,setOf(102L)),auditReplay(records,live,100L..110L))
    }

    @Test fun compareCountersWithoutTreatingPagesAsTime() {
        val a = StorageReading(RangeReply.Summary(300,999,5,299,1,0), 1000)
        val b = StorageReading(RangeReply.Summary(300,888,6,0,2,1), 601000)
        assertEquals(StorageChange(600,-111,true,true),storageChange(a,b))
        assertNull(storageChange(b,a))
        assertNull(storageChange(null,b))
        assertNull(storageChange(a,b.copy(data=b.data.copy(capacityPages=301))))
    }
}
