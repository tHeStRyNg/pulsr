package org.pulsr

import org.junit.Assert.*
import org.junit.Test

class HeartTest {
    @Test fun unsignedAndContact() {
        assertEquals(Heart(180, emptyList()), decode(byteArrayOf(6, -76)))
        assertNull(decode(byteArrayOf(4, 80)))
    }

    @Test fun wideRateEnergyAndTwoIntervals() {
        assertEquals(Heart(72, listOf(1000.0, 750.0)),
            decode(byteArrayOf(25, 72, 0, 2, 0, 0, 4, 0, 3)))
    }

    @Test fun malformedAndImplausible() {
        listOf(byteArrayOf(), byteArrayOf(1, 60), byteArrayOf(0, 0),
            byteArrayOf(16, 72, 1), byteArrayOf(16, 72, 0, 0),
            byteArrayOf(8, 60), byteArrayOf(0, 80, 1), byteArrayOf(32, 75),
            byteArrayOf(1, 60, 1), byteArrayOf(16, 70)).forEach { assertNull(decode(it)) }
    }
}
