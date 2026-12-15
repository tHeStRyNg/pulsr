package org.pulsr

import java.time.LocalDate
import kotlin.math.*

data class Night(val asleepMinutes: Int?, val sdnn: Int?, val resting: Int?,
                 val oxygen: Int? = null, val systolic: Int? = null, val diastolic: Int? = null,
                 val extra: Map<Contributor,Int> = emptyMap(),
                 val rrSpread: Int? = null, val inferred: Boolean = false) {
    init {
        require(rrSpread == null || (inferred && rrSpread in 1..500))
        require(!inferred || sdnn == null)
        require(asleepMinutes == null || asleepMinutes in 120..1200)
        require(sdnn == null || sdnn in 1..500)
        require(extra.all { (k,v) -> k in journalExtras && v in k.range })
        require(oxygen == null || oxygen in 1..100)
        require((systolic == null && diastolic == null) ||
            (systolic != null && diastolic != null && diastolic in 1..299 && systolic in (diastolic + 1)..300))
        require(resting == null || resting in 20..180)
    }
}

data class Morning(val sleep: Double?, val recovery: Double?, val nights: Int, val need: Double)

// ScoreEngine.swift, with missing sleep timing, efficiency and respiratory data.
fun morning(day: LocalDate, log: Map<LocalDate, Night>): Morning {
    val inferred = log[day]?.inferred == true
    val past = (1L..30L).map { log[day.minusDays(it)]?.takeIf { n -> n.inferred == inferred } }
    val today = log[day]
    val debt = past.take(3).sumOf { max(0, BASE_SLEEP_MINUTES - (it?.asleepMinutes ?: BASE_SLEEP_MINUTES)) }
    val need = BASE_SLEEP_MINUTES + min(90.0, debt * .25)
    val sleep = today?.asleepMinutes?.let {
        if (inferred) 100 * min(1.0,it / need) else 100 * (.6 * min(1.0, it / need) + .2 * .7 + .2 * .85)
    }
    val hrv = past.mapNotNull { (if (inferred) it?.rrSpread else it?.sdnn)?.toDouble()?.let(::ln) }
    val recovery = today?.let { n -> if (inferred) n.rrSpread?.takeIf { hrv.size >= 3 } else n.sdnn }?.let {
        var sum = .55 * z(ln(it.toDouble()), hrv, if (inferred) hrv.average() else ln(45.0), .30)
        var weight = .55
        today.resting?.let { rest ->
            sum -= .25 * z(rest.toDouble(), past.mapNotNull { n -> n?.resting?.toDouble() }, 60.0, 5.0)
            weight += .25
        }
        if (sleep != null) {
            sum += .15 * ((sleep / 100 - .85) / .12).coerceIn(-3.0, 2.0)
            weight += .15
        }
        (100 / (1 + exp(-(1.25 * sum / weight + .35)))).coerceIn(1.0, 99.0)
    }
    return Morning(sleep, recovery, hrv.size, need)
}

private fun z(value: Double, history: List<Double>, mean: Double, sd: Double): Double {
    val center = (history.sum() + 4 * mean) / (history.size + 4)
    val sample = history.average()
    val variance = (history.sumOf { (it - sample).pow(2) } + 4 * sd * sd) /
        (max(0, history.size - 1) + 4)
    return ((value - center) / max(sqrt(variance), sd * .35)).coerceIn(-3.0, 3.0)
}

data class Point(val second: Long, val bpm: Int)
data class Load(val strain: Double, val zones: List<Int>)

// UTC minute averages. Only closed, sufficiently covered minutes enter the preview.
class Session {
    private val seconds = linkedMapOf<Long, Point>()
    private val minutes = mutableListOf<Double>()
    private var bucket: Long? = null
    private val samples = mutableMapOf<Long, Int>()

    fun add(point: Point) {
        if (point.second < (seconds.values.lastOrNull()?.second ?: 0)) return
        val minute = point.second / 60
        if (bucket != minute) {
            if (samples.size >= 30) minutes.add(samples.values.average())
            bucket = minute
            samples.clear()
        }
        samples[point.second] = point.bpm
        seconds[point.second] = point
        while (seconds.keys.first() <= point.second - 300) seconds.remove(seconds.keys.first())
    }

    fun trace() = seconds.values.toList()
    fun averages() = minutes.toList()
}

fun load(averages: List<Double>, rest: Int, maximum: Int, female: Boolean): Load? {
    if (averages.isEmpty() || maximum !in 80..240 || rest !in 20 until maximum) return null
    val zones = MutableList(6) { 0 }
    val trimp = averages.sumOf { bpm ->
        val zone = listOf(.5, .6, .7, .8, .9).count { bpm / maximum >= it }
        zones[zone]++
        val reserve = ((bpm - rest) / (maximum - rest)).coerceIn(0.0, 1.0)
        when {
            reserve < .25 -> 0.0
            female -> reserve * .86 * exp(1.67 * reserve)
            else -> reserve * .64 * exp(1.92 * reserve)
        }
    }
    return Load(21 * (1 - exp(-trimp / 125)), zones)
}
