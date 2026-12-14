package org.pulsr

import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecorderTest {
    private val app get() = ApplicationProvider.getApplicationContext<EpochApp>()

    @Test fun durableHistoryDeduplicatesAndExpires() {
        val start = 3600000L
        fun sample(offset: Long, bpm: Int, rr: List<Double> = emptyList()) =
            Observation("test",null,null, Instant.ofEpochMilli(start + offset), Heart(bpm, rr))
        CaptureDb(app,"fixture.db").use { db ->
            db.insert(sample(0,70))
            db.insert(sample(0,70))
            db.insert(sample(500,90,listOf(700.0)))
            db.insert(sample(5000,100))
            db.insert(sample(start,110))
        }
        CaptureDb(app,"fixture.db").use { db ->
            val row = db.hours(start, start * 2).single()
            assertEquals(2, row.seconds)
            assertEquals(90, row.mean)
            assertEquals(1, row.withRR)
            assertEquals(3605L, row.last)
            db.prune(start * 2 + 7 * 86400000L)
            assertEquals(110, db.hours(0,start*3).single().mean)
            db.clear()
            assertTrue(db.hours(0,start*3).isEmpty())
        }
    }

    @Test fun gapsUseMissingSecondsAndIgnoreWindowEdges() {
        CaptureDb(app,"gaps.db").use { db ->
            fun add(second: Long) = db.insert(Observation("sensor",null,null,
                Instant.ofEpochSecond(second),Heart(70,emptyList())))
            assertTrue(db.coverage(0,9000000).gaps.isEmpty())
            listOf(100L,160L,221L,3500L,3601L).forEach(::add)
            val report = db.coverage(0,9000000)
            assertEquals(listOf(ReceptionGap(222,3500),ReceptionGap(3501,3601),ReceptionGap(161,221)),report.gaps)
            assertEquals(2,report.hours.size)
            assertTrue(db.coverage(221000,3500000).gaps.isEmpty())
        }
    }

    @Test fun activityStopDoesNotCancelRecorderAndExplicitStopDoes() {
        val screen = Robolectric.buildActivity(MainActivity::class.java).setup()
        val adapter = app.getSystemService(BluetoothManager::class.java).adapter
        shadowOf(adapter).setEnabled(false)
        val sensor = adapter.getRemoteDevice("02:00:00:00:00:01")
        app.start(Candidate(sensor, "Simulated", -50, false))
        val controller = Robolectric.buildService(Recorder::class.java).create()
        val service = controller.get()
        service.onStartCommand(Intent(app, Recorder::class.java), 0, 1)
        val notices = app.getSystemService(NotificationManager::class.java)
        assertTrue(notices.activeNotifications.any { it.id == 17 && it.notification.actions.size == 1 })
        screen.pause().stop()
        assertEquals("Simulated", app.radio.selected)
        assertEquals(1, app.radio.retries)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        assertEquals(2, app.radio.retries)
        service.onStartCommand(Intent("org.epochhealth.STOP"), 0, 2)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(10))
        assertNull(app.radio.selected)
        assertEquals(0, app.radio.retries)
        controller.destroy()
        screen.destroy()
    }

    @Test fun manualReadingsRemainSeparateFromRecovery() = runBlocking {
        val journal = Journal(app)
        val day = LocalDate.of(2026,1,1)
        val entry = Night(null,null,null,98,120,80,mapOf(Contributor.STEPS to 12345, Contributor.LEAN to 75))
        assertTrue(journal.save(day,entry))
        val copy = Journal(app)
        copy.read()
        assertEquals(entry, copy.entries[day])
        assertNull(morning(day,copy.entries).recovery)
        assertThrows(IllegalArgumentException::class.java) { entry.copy(oxygen=101) }
        assertThrows(IllegalArgumentException::class.java) { entry.copy(diastolic=null) }
        assertThrows(IllegalArgumentException::class.java) { entry.copy(diastolic=130) }
        assertTrue(copy.save(day,null))
    }

    @Test fun boundedBackoff() {
        assertEquals(listOf(2,4,8,16,30,30,30), (0..6).map(::retryDelay))
    }
}
