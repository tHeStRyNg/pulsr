package org.pulsr

import java.nio.ByteBuffer
import java.nio.ByteOrder

// Offline research only. Never treat candidate fields as validated observations.
// Format 1, historical record layout 18. See docs/WHOOP5_PROTOCOL.md.
internal data class HistoricalCandidate(
    val index: Long, val epochSecond: Long, val bpm: Int, val rrTicks: List<Int>,
    val qualityBits: Int, val activityCode: Int?, val motionCounter: Int = 0
)

internal enum class BandState { AWAKE, STILL, ASLEEP, UP }

// Keep archive candidates local to Device. Never convert optical status bytes to percentages.
internal data class ArchiveFields(val index: Long, val second: Long, val cardiac: HistoricalCandidate?,
                                  val temperatureC: Double?, val state: BandState?, val opticalCode: Int?)

internal fun inspectHistory(frame: ByteArray, expectedTime: LongRange) =
    inspectFields(frame,expectedTime)?.cardiac

internal fun inspectFields(frame: ByteArray, expectedTime: LongRange): ArchiveFields? {
    if (frame.size != 124) return null
    val bytes = ByteBuffer.wrap(frame).order(ByteOrder.LITTLE_ENDIAN)
    fun u8(at: Int) = frame[at].toInt() and 255
    fun u16(at: Int) = bytes.getShort(at).toInt() and 65535
    fun u32(at: Int) = bytes.getInt(at).toLong() and 0xffffffffL
    if (u8(0) != 0xaa || u8(1) != 1 || u16(2) != frame.size - 8) return null
    if (!formatOneValid(frame)) return null
    if (u8(8) != 47 || u8(9) != 18 || u32(15) !in expectedTime) return null
    val index = u32(11)
    val second = u32(15)
    val count = u8(23)
    val cardiac = if (count <= 4 && u8(22) in 20..250) {
        val ticks = List(count) { u16(24 + it * 2) }
        if (ticks.any { it == 0 }) null else HistoricalCandidate(index,second,u8(22),ticks,u8(36),
            u8(63).takeIf { it in 0..2 },u16(57))
    } else null
    val temp = bytes.getShort(73).toInt().takeIf { it in 500..4500 }?.div(100.0)
    val flags = u8(81)
    val state = if (flags < 64) BandState.entries[flags shr 4] else null
    return ArchiveFields(index,second,cardiac,temp,state,u8(82).takeIf { it != 0 })
}

// Only count changes across adjacent seconds in a single archive. Skip resets,
// wraps and large jumps until the firmware's counter semantics are verified.
internal fun motionChanges(rows: List<HistoricalCandidate>, zone: java.time.ZoneId): Map<java.time.LocalDate,Int> {
    val totals = mutableMapOf<java.time.LocalDate,Int>()
    fun date(row: HistoricalCandidate) = java.time.Instant.ofEpochSecond(row.epochSecond).atZone(zone).toLocalDate()
    for ((a,b) in rows.zipWithNext()) {
        if (b.epochSecond != a.epochSecond + 1 || date(a) != date(b)) continue
        val change = b.motionCounter - a.motionCounter
        if (change !in 0..8) continue
        val day = date(b)
        totals[day] = (totals[day] ?: 0) + change
    }
    return totals
}
