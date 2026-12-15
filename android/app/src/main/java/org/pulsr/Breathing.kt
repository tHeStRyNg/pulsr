package org.pulsr

import kotlin.math.*

// Research method and local screening policy in docs/DATA_MODEL.md.
// One ordered minute of bracelet RR packets. Never interpolate across a missing minute.
internal class BreathingMinute {
    private val beats = mutableListOf<Double>()
    private var first = -1L
    private var last = -1L
    private var elapsed = 0.0
    private var valid = true

    fun packet(time: Long, intervals: List<Double>) {
        if (first < 0) first = time
        else {
            if (time-last !in 1L..3000L) valid = false
            elapsed += intervals.sum()
            if (abs(elapsed-(time-first)) > 750) valid = false
        }
        last = time
        beats.addAll(intervals)
    }

    fun rate(): Double? {
        if (!valid || last-first < 55000 || beats.size < 30 ||
            beats.any { it !in 300.0..2000.0 } || beats.sum() !in 57000.0..63000.0) return null
        val center = beats.sorted()[beats.size/2]
        if (beats.any { abs(it-center) > .2*center }) return null
        // Interpolate the RR series onto a 4 Hz grid, with no extrapolation.
        val t = DoubleArray(beats.size)
        for (i in 1..beats.lastIndex) {
            if (abs(beats[i]-beats[i-1]) >= 200) return null
            t[i] = t[i-1]+beats[i]
        }
        var j = 1
        val x = DoubleArray((t.last()/250).toInt()+1) { i ->
            val ms = i*250.0
            while (t[j] < ms) j++
            beats[j-1]+(beats[j]-beats[j-1])*(ms-t[j-1])/(t[j]-t[j-1])
        }
        val mid = x.lastIndex/2.0
        val mean = x.average()
        val slope = x.indices.sumOf { (it-mid)*(x[it]-mean) } / x.indices.sumOf { (it-mid).pow(2) }
        for (i in x.indices) x[i] = (x[i]-mean-slope*(i-mid))*(1-cos(2*PI*i/x.lastIndex))/2
        if (x.sumOf { it*it } < 4*x.size) return null

        // Goertzel power at one-breath/min intervals. Reject boundary peaks and
        // competing rhythms instead of forcing the largest bin into a result.
        val limit = min(30, floor(30000/beats.average()).toInt())
        val power = DoubleArray(limit+1)
        for (rate in 6..limit) {
            val factor = 2*cos(2*PI*rate/240)
            var a = 0.0
            var b = 0.0
            for (v in x) {
                val next = v+factor*a-b
                b = a
                a = next
            }
            power[rate] = (a*a+b*b-factor*a*b).coerceAtLeast(0.0)
        }
        val peak = power.indices.maxBy { power[it] }
        if (peak <= 6 || peak >= limit) return null
        val local = power[peak-1]+power[peak]+power[peak+1]
        return peak.toDouble().takeIf { local >= .70*power.sum() && power[peak] >= .35*power.sum() }
    }
}

internal data class BreathingSummary(val eligible: Int, val rates: List<Double>) {
    val required = max(10,ceil(eligible*.1).toInt())
    val median: Double? get() {
        if (rates.size < required) return null
        val sorted = rates.sorted()
        return (sorted[(sorted.size-1)/2]+sorted[sorted.size/2])/2
    }
}
