package org.pulsr

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.Instant
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class Hour(val start: Long, val seconds: Int, val low: Int, val high: Int,
                val mean: Int, val withRR: Int, val last: Long)

data class ReceptionGap(val firstMissing: Long, val resumed: Long) {
    val seconds get() = resumed - firstMissing
}
data class Coverage(val hours: List<Hour>, val gaps: List<ReceptionGap>)

// SQLite is confined to one worker. A stable session survives transient GATT drops.
internal class CaptureDb(context: Context, name: String = "capture.db") : SQLiteOpenHelper(context, name, null, 1) {
    init { setWriteAheadLoggingEnabled(true) }
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE samples (
            received INTEGER NOT NULL, session TEXT NOT NULL, model TEXT, firmware TEXT,
            bpm INTEGER NOT NULL, rr_ms TEXT, source TEXT NOT NULL, quality TEXT NOT NULL,
            PRIMARY KEY(received, session)) WITHOUT ROWID""")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) =
        error("Unsupported recording schema")

    fun insert(o: Observation) {
        writableDatabase.execSQL("INSERT OR IGNORE INTO samples VALUES (?,?,?,?,?,?,?,?)",
            arrayOf<Any?>(o.received.toEpochMilli(), o.sessionDevice, o.model, o.firmware,
                o.reading.bpm, o.reading.rrMs.takeIf { it.isNotEmpty() }?.joinToString(","),
                o.source, o.quality))
    }

    internal fun autoNight(from: Long, until: Long): AutoNight {
        val rows = readableDatabase.rawQuery("""
            SELECT stamp/60, avg(rate), min(session) FROM (
                SELECT received/1000 AS stamp, avg(bpm) AS rate, min(session) AS session
                FROM samples WHERE received >= ? AND received < ? AND source='BLE HRS'
                AND firmware='50.44.1.0'
                GROUP BY received/1000 HAVING count(DISTINCT session)=1
            ) GROUP BY stamp/60 HAVING count(*) >= 45 AND count(DISTINCT session)=1 ORDER BY stamp/60
        """,arrayOf(from.toString(),until.toString())).use { c ->
            buildList { while (c.moveToNext()) add(WristMinute(c.getLong(0),c.getDouble(1),c.getString(2))) }
        }
        val window = sleepWindow(rows) ?: return AutoNight(null,rows.size,null)
        val valid = window.minutes.mapTo(hashSetOf()) { it.minute }
        val rates = mutableListOf<Double>()
        var minute = -1L
        var respiration = BreathingMinute()
        fun endMinute() {
            if (minute in valid) respiration.rate()?.let { rates.add(it) }
        }
        val spreads = mutableListOf<Int>()
        val rms = mutableListOf<Double>()
        val complete = valid.map { it/5 }.distinct().filter { block ->
            (0..4).all { block*5+it in valid }
        }.toSet()
        val beats = mutableListOf<Double>()
        var block = -1L
        var first = 0L
        var previous = 0L
        var gap = false
        var firstPacketMs = 0.0
        var totalMs = 0.0
        var timingMismatch = false
        fun finish() {
            if (gap || previous-first < 285000 || block !in complete) return
            val spread = rrSpread(beats) ?: return
            spreads.add(spread)
            if (!timingMismatch) rmssd(beats)?.let { rms.add(it) }
        }
        readableDatabase.rawQuery("""
            SELECT received,rr_ms FROM samples WHERE received >= ? AND received < ? AND session=?
              AND source='BLE HRS' AND firmware='50.44.1.0' AND rr_ms IS NOT NULL ORDER BY received
        """,arrayOf((window.start*60000).toString(),(window.end*60000).toString(),
            window.minutes.first().session)).use { c ->
            while (c.moveToNext()) {
                val t = c.getLong(0)
                if (t/300000 != block) {
                    finish()
                    block = t/300000
                    first = t
                    beats.clear()
                    totalMs = 0.0
                    timingMismatch = false
                    gap = false
                } else if (t-previous > 5000) gap = true
                previous = t
                if (minute != t/60000) {
                    endMinute()
                    minute = t/60000
                    respiration = BreathingMinute()
                }
                val intervals = c.getString(1).split(',').map { it.toDoubleOrNull() ?: Double.NaN }
                if (minute in valid) respiration.packet(t,intervals)
                for (beat in intervals) {
                    beats.add(beat)
                    totalMs += beat
                }
                if (first == t) firstPacketMs = totalMs
                // Reject sustained timing drift compatible with missing or duplicate beats.
                if (kotlin.math.abs(totalMs-firstPacketMs-(t-first)) > 2000) timingMismatch = true
            }
            finish()
        }
        endMinute()
        return AutoNight(window,rows.size,if (spreads.size >= 3) spreads.sorted()[spreads.size/2] else null,
            OvernightHrv(complete.size,rms),BreathingSummary(valid.size,rates))
    }

    fun prune(now: Long) {
        writableDatabase.delete("samples", "received < ?", arrayOf((now - 7L * 86400000).toString()))
    }

    fun hours(from: Long, to: Long): List<Hour> = readableDatabase.rawQuery("""
        SELECT second/3600*3600, count(*), min(bpm), max(bpm), round(avg(bpm)), sum(rr), max(second)
        FROM (SELECT received/1000 AS second, avg(bpm) AS bpm, max(rr_ms IS NOT NULL) AS rr
              FROM samples WHERE received >= ? AND received < ? GROUP BY received/1000)
        GROUP BY second/3600 ORDER BY second/3600 DESC""",
        arrayOf(from.toString(), to.toString())).use { c ->
        buildList {
            while (c.moveToNext()) add(Hour(c.getLong(0), c.getInt(1), c.getInt(2), c.getInt(3),
                c.getInt(4), c.getInt(5), c.getLong(6)))
        }
    }

    // Only internal gaps are observable. No assumption that the strap was being worn.
    fun coverage(from: Long, to: Long): Coverage {
        val missing = readableDatabase.rawQuery("""
            WITH observed AS (
                SELECT DISTINCT received / 1000 AS stamp FROM samples
                WHERE received >= ? AND received < ?
            ), adjacent AS (
                SELECT stamp, lag(stamp) OVER (ORDER BY stamp) AS prior FROM observed
            )
            SELECT prior+1, stamp FROM adjacent WHERE stamp - prior > 60
            ORDER BY stamp - prior DESC, stamp DESC""", arrayOf(from.toString(),to.toString())).use { c ->
            buildList {
                while (c.moveToNext()) add(ReceptionGap(c.getLong(0),c.getLong(1)))
            }
        }
        return Coverage(hours(from,to),missing)
    }

    // One vote per received second. Exclude incomplete minutes and ambiguous overlaps.
    fun dailyMinutes(startMs: Long, nowMs: Long): List<Double> = readableDatabase.rawQuery("""
        SELECT avg(pulse) FROM (
            SELECT received / 1000 AS stamp, avg(bpm) AS pulse FROM samples
            WHERE received >= ? AND received < ? AND source = 'BLE HRS'
            GROUP BY received / 1000 HAVING count(DISTINCT session) = 1
        ) GROUP BY stamp / 60 HAVING count(*) >= 30 ORDER BY stamp / 60
    """, arrayOf(startMs.toString(), (nowMs / 60000 * 60000).toString())).use { cursor ->
        buildList { while (cursor.moveToNext()) add(cursor.getDouble(0)) }
    }

    internal fun compareCandidates(rows: List<HistoricalCandidate>): ReplayAudit {
        require(rows.isNotEmpty() && rows.size <= 529)
        val window = rows.minOf { it.epochSecond }..rows.maxOf { it.epochSecond }
        val wanted = rows.mapTo(hashSetOf()) { it.epochSecond }
        val points = readableDatabase.rawQuery("""
            SELECT received/1000,bpm FROM samples
            WHERE received >= ? AND received < ? AND source='BLE HRS'
        """,arrayOf((window.first * 1000).toString(),((window.last+1)*1000).toString())).use { c ->
            buildList {
                while (c.moveToNext()) if (c.getLong(0) in wanted) add(Point(c.getLong(0),c.getInt(1)))
            }
        }
        return auditReplay(rows,points,window)
    }

    internal fun pulseWindow(end: Long, step: Int): PulseWindow {
        require(step in listOf(1,12,288))
        val start = end - 300L * step
        val bins = arrayOfNulls<Band>(300)
        readableDatabase.rawQuery("""
            SELECT (stamp - ?) / $step AS slot, min(rate), max(rate), avg(rate), count(*), sum(rr)
            FROM (SELECT received/1000 AS stamp, avg(bpm) AS rate, max(rr_ms IS NOT NULL) AS rr
                  FROM samples WHERE received >= ? AND received < ? AND source='BLE HRS'
                  GROUP BY received/1000 HAVING count(DISTINCT session)=1)
            GROUP BY slot ORDER BY slot
        """,arrayOf(start.toString(),(start*1000).toString(),(end*1000).toString())).use { c ->
            while (c.moveToNext()) bins[c.getInt(0)] = Band(c.getFloat(1), c.getFloat(2),
                c.getFloat(3), c.getInt(4), c.getInt(5))
        }
        return PulseWindow(start,step,bins.toList())
    }

    fun clear() { writableDatabase.delete("samples", null, null) }
}

class History(context: Context) {
    private val db = CaptureDb(context)
    private val io = Executors.newSingleThreadExecutor()
    private var nextCleanup = 0L
    val error = MutableStateFlow(false)

    private fun cleanup(now: Long) {
        if (now >= nextCleanup) {
            db.prune(now)
            nextCleanup = now + 3600000
        }
    }

    fun maintain() {
        io.execute {
            runCatching { cleanup(System.currentTimeMillis()) }.onFailure { error.value = true }
        }
    }

    fun record(value: Observation) {
        io.execute {
            try {
                cleanup(value.received.toEpochMilli())
                db.insert(value)
            } catch (_: RuntimeException) { error.value = true }
        }
    }

    val cleared = MutableStateFlow(0L)

    internal suspend fun compare(rows: List<HistoricalCandidate>): ReplayAudit? =
        suspendCancellableCoroutine { result ->
            io.execute { result.resume(runCatching { db.compareCandidates(rows) }.getOrNull()) }
        }

    internal suspend fun pulse(end: Long, step: Int): PulseWindow? =
        suspendCancellableCoroutine { result ->
            io.execute {
                val value = runCatching { db.pulseWindow(end, step) }.getOrNull()
                if (value == null) error.value = true
                result.resume(value)
            }
        }

    suspend fun dailyMinutes(start: Instant, now: Instant): List<Double>? =
        suspendCancellableCoroutine { result ->
            io.execute {
                val minutes = runCatching {
                    db.dailyMinutes(start.toEpochMilli(), now.toEpochMilli())
                }.getOrNull()
                if (minutes == null) error.value = true
                result.resume(minutes)
            }
        }

    internal suspend fun autoNight(day: java.time.LocalDate, zone: java.time.ZoneId, now: Instant): AutoNight? =
        suspendCancellableCoroutine { result ->
            io.execute {
                val (start,end) = overnightBounds(day,zone)
                val value = runCatching {
                    db.autoNight(maxOf(start.toEpochMilli(),now.toEpochMilli()-7L*86400000),
                        minOf(end.toEpochMilli(),now.toEpochMilli()/60000*60000))
                }.getOrNull()
                if (value == null) error.value = true
                result.resume(value)
            }
        }

    suspend fun summary(start: Instant, end: Instant): Coverage? = suspendCancellableCoroutine { result ->
        io.execute {
            val rows = runCatching {
                cleanup(System.currentTimeMillis())
                db.coverage(start.toEpochMilli(), end.toEpochMilli())
            }.getOrNull()
            if (rows == null) error.value = true
            result.resume(rows)
        }
    }

    suspend fun clear(): Boolean = suspendCancellableCoroutine { result ->
        io.execute {
            val ok = runCatching { db.clear() }.isSuccess
            error.value = !ok
            if (ok) cleared.value++
            result.resume(ok)
        }
    }
}
