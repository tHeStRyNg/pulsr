package org.pulsr

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class Contributor(val label: String, val unit: String, val range: IntRange) {
    SLEEP("Sleep duration","h",120..1200),
    CONSISTENCY("Sleep consistency","%",0..100),
    EASY("Zones 1–3","min/day",0..1440),
    HARD("Zones 4–5","min/day",0..1440),
    STRENGTH("Strength training","min/day",0..1440),
    STEPS("Daily steps","steps",0..200000),
    REST("Resting HR","bpm",20..180),
    VO2("VO₂ max","ml/kg/min",1..120),
    LEAN("Lean body mass","%",1..100);

    fun value(n: Night): Double? = when (this) {
        SLEEP -> n.asleepMinutes?.div(60.0)
        REST -> n.resting?.toDouble()
        else -> n.extra[this]?.toDouble()
    }
}

val journalExtras = Contributor.entries.filter { it != Contributor.SLEEP && it != Contributor.REST }
data class AgeProfile(val years: Int, val femaleNorm: Boolean?) {
    init { require(years in 18..120) }
}
data class Factor(val mean: Double?, val count: Int, val years: Double?)
data class Span(val asOf: LocalDate, val recoveries: Int, val age: Double?,
                val pace: Double?, val factors: Map<Contributor, Factor>)

private fun factors(days: List<Night>, profile: AgeProfile?): Map<Contributor, Factor> =
    Contributor.entries.associateWith { metric ->
        val values = days.mapNotNull(metric::value)
        val avg = values.takeIf { it.isNotEmpty() }?.average()
        // Swift Body Age coefficients only for matching inputs. Other metrics have no weight.
        val delta = if (avg == null || values.size < 7 || profile == null) null else when (metric) {
            Contributor.SLEEP -> if (avg < 7) (7 - avg) * 1.2 else -.5
            Contributor.CONSISTENCY -> (.8 - avg / 100) * 4
            Contributor.STEPS -> (-(avg - 7000) / 1000 * .25).coerceIn(-1.5, 2.0)
            Contributor.REST -> ((avg - 62) * .15).coerceIn(-3.0,4.0)
            Contributor.VO2 -> profile.femaleNorm?.let {
                val norm = (if (it) 43.0 else 50.0) - .32 * (profile.years - 20).coerceAtLeast(0)
                (-(avg - norm) * .45).coerceIn(-6.0,6.0)
            }
            else -> null
        }
        Factor(avg,values.size,delta)
    }

// Every dated positive SDNN entry generates exactly one recovery in morning().
fun recoveryDays(day: LocalDate, log: Map<LocalDate,Night>) =
    (0L..30L).count { log[day.minusDays(it)]?.sdnn != null }

fun healthspan(day: LocalDate, log: Map<LocalDate,Night>, profile: AgeProfile?): Span {
    val sunday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
    val count = recoveryDays(day, log)
    // Initial unlock can happen mid-week. Subsequent weekly windows end Sunday.
    val cutoff = if (count >= 21 && recoveryDays(sunday,log) < 21)
        (0L..6L).map { sunday.plusDays(it) }.first { it <= day && recoveryDays(it,log) >= 21 }
    else sunday
    val eligible = profile?.takeIf { count >= 21 && recoveryDays(cutoff,log) >= 21 }
    val days = log.filterKeys { it > cutoff.minusMonths(6) && it <= cutoff }
    val recent = days.filterKeys { it > cutoff.minusDays(30) }
    val long = factors(days.values.toList(),eligible)
    val short = factors(recent.values.toList(),eligible)
    val inputs = long.filterValues { it.years != null }.keys
    val delta = inputs.sumOf { long.getValue(it).years!! }.coerceIn(-12.0,12.0)
    val age = if (inputs.isEmpty() || eligible == null) null else eligible.years + delta
    val pace = if (age != null && inputs.all {
        short.getValue(it).years != null && long.getValue(it).count > short.getValue(it).count
    }) {
        val projected = inputs.sumOf { short.getValue(it).years!! }.coerceIn(-12.0,12.0)
        (1 + 2 * (projected - delta)).coerceIn(-1.0,3.0)
    } else null
    return Span(cutoff,count,age,pace,long)
}

fun stressLevel(points: List<Point>, rest: Int?, maximum: Int?): Double? {
    if (rest == null || maximum == null || maximum !in 80..240 || rest !in 20 until maximum) return null
    if (points.isEmpty()) return null
    return points.map { 3 * ((it.bpm - rest - 5) / (.35 * (maximum - rest))).coerceIn(0.0,1.0) }.average()
}

fun cycleLengths(dates: Collection<LocalDate>): List<Long> =
    dates.distinct().sorted().zipWithNext { a,b -> b.toEpochDay() - a.toEpochDay() }
