package org.pulsr

import java.time.*
import kotlin.math.*

internal data class WristMinute(val minute: Long, val pulse: Double, val session: String)
internal data class SleepWindow(val minutes: List<WristMinute>, val rest: Int) {
    val start get() = minutes.first().minute
    val end get() = minutes.last().minute + 1
}
internal data class AutoNight(val window: SleepWindow?, val covered: Int, val variability: Int?,
                             val hrv: OvernightHrv = OvernightHrv(0,emptyList()),
                             val breathing: BreathingSummary? = null) {
    fun night() = window?.let { Night(it.minutes.size,null,it.rest,rrSpread=variability,inferred=true) }
}

// Experimental v1. Require a sustained relative drop and higher HR on both sides.
// Gaps and high minutes never count as sleep. A long gap breaks the candidate.
internal fun sleepWindow(rows: List<WristMinute>): SleepWindow? {
    if (rows.size < 140) return null
    val rates = rows.map { it.pulse }.sorted()
    val threshold = rates[rates.size * 35 / 100] + 4
    val low = rows.filter { it.pulse <= threshold }
    val runs = mutableListOf<MutableList<WristMinute>>()
    for (row in low) {
        val last = runs.lastOrNull()?.lastOrNull()
        if (last == null || row.minute-last.minute !in 1..5 || last.session != row.session)
            runs.add(mutableListOf())
        runs.last().add(row)
    }
    for (run in runs.sortedByDescending { it.size }) {
        val first = run.first().minute
        val last = run.last().minute
        if (run.size !in 120..840 || run.size < (last-first+1)*.9) continue
        val rest = run.map { it.pulse }.sorted()[run.size/2].roundToInt()
        if (rest !in 20..180) continue
        fun elevated(range: LongRange) = rows.count {
            it.session == run.first().session && it.minute in range && it.pulse >= max(threshold+1,rest+8.0)
        } >= 10
        if (elevated(first-30 until first) && elevated(last+1..last+30)) return SleepWindow(run,rest)
    }
    return null
}

// Five-minute RR sample deviation, a screening proxy. No beat classification or RMSSD substitution.
internal fun rrSpread(intervals: List<Double>): Int? {
    if (intervals.size < 100 || intervals.sum() !in 285000.0..315000.0) return null
    if (intervals.any { it !in 300.0..2000.0 }) return null
    val median = intervals.sorted()[intervals.size/2]
    if (intervals.any { abs(it-median) > median*.2 }) return null
    val mean = intervals.average()
    return sqrt(intervals.sumOf { (it-mean).pow(2) }/(intervals.size-1)).roundToInt().takeIf { it in 1..500 }
}

internal fun overnightBounds(day: LocalDate, zone: ZoneId) =
    day.minusDays(1).atTime(18,0).atZone(zone).toInstant() to day.atTime(12,0).atZone(zone).toInstant()

internal fun versionDate(day: LocalDate, version: String): String {
    val date = day.format(java.time.format.DateTimeFormatter.ofPattern("EEE, MMM, d",java.util.Locale.ENGLISH))
    return date.uppercase(java.util.Locale.ENGLISH) + " - v" + version.substringBefore('-')
}

// Experimental RR-derived RMSSD in ms. Do not join beats across windows or mix with SDNN.
internal fun rmssd(intervals: List<Double>): Double? {
    if (intervals.size < 2 || intervals.any { it !in 300.0..2000.0 }) return null
    val squared = (1 until intervals.size).sumOf { i -> (intervals[i]-intervals[i-1]).pow(2) }
    return sqrt(squared/(intervals.size-1))
}

internal data class OvernightHrv(val eligible: Int, val blocks: List<Double>) {
    val median: Double? get() {
        if (blocks.isEmpty()) return null
        val ordered = blocks.sorted()
        return (ordered[(ordered.size-1)/2]+ordered[ordered.size/2])/2
    }
    val description: String get() = when {
        eligible == 0 -> "No complete five-minute sleep windows."
        blocks.isEmpty() -> "RR coverage or interval quality was insufficient."
        blocks.size < 3 -> "Limited sample. One or two windows may not represent the night."
        else -> "Median of qualifying five-minute windows."
    }
}
