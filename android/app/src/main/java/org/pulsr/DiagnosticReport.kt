package org.pulsr

import java.util.Locale

// One recording, including retries. Use elapsedRealtime, never phone wall time.
internal class RecoveryStats {
    private var lastValid: Long? = null
    private var interrupted = false
    var count = 0
        private set
    var longestMs = 0L
        private set

    fun reset() {
        lastValid = null
        interrupted = false
        count = 0
        longestMs = 0
    }

    fun interrupted(now: Long) {
        if (lastValid != null && now >= lastValid!!) interrupted = true
    }

    fun received(now: Long) {
        val prior = lastValid
        if (interrupted && prior != null) {
            count++
            longestMs = maxOf(longestMs, now - prior)
        }
        interrupted = false
        lastValid = now
    }
}

// No raw packets, names, addresses, timestamps, journal fields or biometric values.
internal fun diagnosticReport(
    firmware: String?, retries: Int, recoveries: Int, longestMs: Long,
    result: ProbeView?, change: StorageChange?, coverage: Coverage?,
    snapshotAgeMs: Long? = null, linkGapMs: Long? = null
): String = buildString {
    appendLine("EPOCH Health 0.7 | Diagnostics v2")
    val version = firmware?.takeIf { it.matches(Regex("""[0-9]{1,3}(\.[0-9]{1,3}){2,3}""")) }
    appendLine("Firmware = ${version ?: "unavailable"}")
    appendLine("Current recording | retry events = $retries")
    appendLine("HR stream restorations = $recoveries")
    if (recoveries > 0) appendLine("Longest HR interruption across retries (ms) = $longestMs")
    appendLine("Phone | last 24 hours, all local sessions")
    if (coverage == null) appendLine("Coverage unavailable") else {
        appendLine("Seconds with HR = ${coverage.hours.sumOf { it.seconds }}")
        appendLine("Seconds with RR = ${coverage.hours.sumOf { it.withRR }}")
        appendLine("Internal gaps >= 60s = ${coverage.gaps.size}")
        appendLine("Longest internal gap (s) = ${coverage.gaps.maxOfOrNull { it.seconds } ?: 0}")
        appendLine("Includes deliberate stops and phone clock changes.")
    }
    val range = result?.summary
    val outcome = when {
        result == null -> "not queried on this link"
        result.running -> "pending"
        range != null -> "metadata received"
        "timed out" in result.message -> "timeout"
        "layout" in result.message -> "unsupported layout"
        "refused" in result.message -> "refused"
        else -> "failed"
    }
    appendLine("Strap range = $outcome")
    if (result?.message?.contains("cleanup unconfirmed") == true) appendLine("Cleanup unconfirmed")
    if (range != null) {
        snapshotAgeMs?.let { appendLine("Range snapshot age at preview (ms) = $it") }
        appendLine("Estimated records = ${range.estimatedRecords}")
        appendLine("Page slots = ${range.capacityPages}")
        appendLine("Read / write / trim / wrap = ${range.readPage} / ${range.writePage} / ${range.trimPage} / ${range.wraps}")
        change?.let {
            appendLine("Elapsed seconds including connected time = ${it.seconds}")
            linkGapMs?.let { gap -> appendLine("App link downtime between probes (ms) = $gap") }
            appendLine("Estimate change = ${it.recordDelta}")
            appendLine("Write moved = ${it.positionChanged}, trim moved = ${it.trimChanged}")
            if (it.seconds > 0 && it.recordDelta >= 0)
                appendLine("Net estimate change per second = " +
                    String.format(Locale.ROOT, "%.4f", it.recordDelta.toDouble() / it.seconds))
        }
    }
    append("Metadata only. No strap history downloaded or record types verified.")
}
