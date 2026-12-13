package org.pulsr

import java.time.Instant
import kotlinx.coroutines.flow.StateFlow

interface BiometricDataSource {
    val latest: StateFlow<Observation?>
}

data class Observation(
    val sessionDevice: String,
    val model: String?,
    val firmware: String?,
    val received: Instant,
    val reading: Heart,
    val source: String = "BLE HRS",
    val measured: Instant? = null,
    val frequencyHz: Double? = null,
    val quality: String = "Range checked, unverified"
)

data class Heart(val bpm: Int, val rrMs: List<Double>)

// Bluetooth SIG Heart Rate Measurement. No sensor clock or sequence number.
fun decode(bytes: ByteArray): Heart? {
    var index = 0
    fun octet() = bytes.getOrNull(index++)?.toInt()?.and(255)
    fun word(): Int? {
        val lo = octet() ?: return null
        return lo + ((octet() ?: return null) shl 8)
    }
    val flags = octet() ?: return null
    if (flags and 224 != 0 || flags and 6 == 4) return null
    val bpm = (if (flags and 1 == 0) octet() else word()) ?: return null
    if (bpm !in 20..250) return null
    if (flags and 8 != 0 && word() == null) return null
    val intervals = mutableListOf<Double>()
    if (flags and 16 != 0) {
        do {
            val ms = (word() ?: return null) * 1000.0 / 1024
            if (ms !in 240.0..3000.0) return null
            intervals.add(ms)
        } while (index < bytes.size)
    }
    return if (index == bytes.size) Heart(bpm, intervals) else null
}

internal fun retryDelay(attempt: Int) = minOf(60, 2 shl attempt.coerceIn(0, 5))
