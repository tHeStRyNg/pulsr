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

    @Test fun dailyMinutesSurviveReopenAndExcludeGapsAndOpenMinute() {
        CaptureDb(app,"day.db").use { db ->
            fun add(t: Long, bpm: Int, session: String) = db.insert(
                Observation(session,null,null, Instant.ofEpochMilli(t),Heart(bpm,emptyList())))
            for (i in 0L..29L) {
                add(i*1000, 50, "yesterday")
                add(60000+i*1000, 80, "one")
                add(120000+i*1000, 120, "two")
                add(180000+i*1000, 150, "two")
                add(240000+i*1000, 180, "two")
            }
            add(60500,140,"one")
            add(180000,100,"other")
        }
        CaptureDb(app,"day.db").use { db ->
            val values = db.dailyMinutes(60000,275000)
            assertEquals(listOf(81.0,120.0), values)
            assertEquals(2, load(values,60,180,false)!!.zones.sum())
            db.clear()
            assertTrue(db.dailyMinutes(60000,275000).isEmpty())
        }
    }

    @Test fun chartPreservesEmptySecondsAndWeightsEachSecondOnce() {
        CaptureDb(app,"timeline.db").use { db ->
            fun add(at: Long, rate: Int, session: String = "a") = db.insert(
                Observation(session,null,null,Instant.ofEpochMilli(at),Heart(rate,listOf(800.0))))
            add(900000,60)
            add(900500,100)
            add(901000,150)
            add(901100,110,"b")
            add(903000,100)
            add(1000000,200)
            val candidates = listOf(901L,902L,903L).map {
                HistoricalCandidate(it,it,100,emptyList(),0,null)
            }
            val compare = db.compareCandidates(candidates)
            assertEquals(1,compare.conflicts)
            assertEquals(1,compare.matched)
            assertEquals(setOf(902L),compare.uncovered)
            val recent = db.pulseWindow(1000,1)
            assertEquals(90,recent.average)
            assertEquals(2,recent.count)
            assertNull(recent.bins[201])
            assertEquals(80,recent.min)
            val wide = db.pulseWindow(1000,12)
            assertEquals(2,wide.count)
            assertEquals(2,wide.active.single().rr)
            assertEquals(100,wide.max)
            db.clear()
            assertNull(db.pulseWindow(1000,288).average)
        }
    }

    @Test fun inferredNightFromCapturedSecondsOnly() {
        CaptureDb(app,"autonight.db").use { db ->
            db.writableDatabase.execSQL("""
                WITH RECURSIVE ticks(i) AS (SELECT 0 UNION ALL SELECT i+1 FROM ticks WHERE i<10799)
                INSERT INTO samples
                SELECT i*1000,'sensor',NULL,'50.44.1.0',CASE WHEN i/60 BETWEEN 20 AND 159 THEN 60 ELSE 78 END,
                       CASE WHEN i%2=0 THEN '950' ELSE '1050' END,'BLE HRS','test' FROM ticks
            """)
            val auto = db.autoNight(0L,10800000L)
            assertEquals(140,auto.night()?.asleepMinutes)
            assertEquals(50,auto.variability)
            assertEquals(28,auto.hrv.eligible)
            assertEquals(28,auto.hrv.blocks.size)
            assertEquals(100.0,auto.hrv.median!!,.001)
            db.writableDatabase.execSQL("UPDATE samples SET rr_ms=NULL WHERE received/1000%300 BETWEEN 80 AND 83")
            assertNull(db.autoNight(0L,10800000L).hrv.median)
            assertEquals(60,auto.window?.rest)
            db.writableDatabase.execSQL("UPDATE samples SET rr_ms=CASE received/1000%4 WHEN 1 THEN '1040' WHEN 3 THEN '960' ELSE '1000' END")
            val breathing = db.autoNight(0L,10800000L).breathing!!
            assertEquals(140,breathing.rates.size)
            assertEquals(15.0,breathing.median!!,.01)
            db.writableDatabase.execSQL("UPDATE samples SET rr_ms=NULL")
            assertNull(db.autoNight(0L,10800000L).variability)
            assertNull(db.autoNight(0L,10800000L).breathing?.median)
            db.writableDatabase.execSQL("UPDATE samples SET firmware=NULL")
            assertNull(db.autoNight(0L,10800000L).night())
        }
    }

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
