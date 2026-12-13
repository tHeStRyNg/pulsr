package org.pulsr

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

// Offline research only. Never treat candidate fields as validated observations.
// Format 1, historical record layout 18. See docs/WHOOP5_PROTOCOL.md.
internal data class HistoricalCandidate(
    val index: Long, val epochSecond: Long, val bpm: Int, val rrTicks: List<Int>,
    val qualityBits: Int, val activityCode: Int?
)

internal fun inspectHistory(frame: ByteArray, expectedTime: LongRange): HistoricalCandidate? {
    if (frame.size != 124) return null
    val bytes = ByteBuffer.wrap(frame).order(ByteOrder.LITTLE_ENDIAN)
    fun u8(at: Int) = frame[at].toInt() and 255
    fun u16(at: Int) = bytes.getShort(at).toInt() and 65535
    fun u32(at: Int) = bytes.getInt(at).toLong() and 0xffffffffL
    if (u8(0) != 0xaa || u8(1) != 1 || u16(2) != frame.size - 8) return null
    var check = 0xffff
    for (i in 0..5) {
        check = check xor u8(i)
        repeat(8) {
            check = (check ushr 1) xor (if (check and 1 == 1) 0xa001 else 0)
        }
    }
    if (check != u16(6)) return null
    if (CRC32().apply { update(frame, 8, 112) }.value != u32(120)) return null
    if (u8(8) != 47 || u8(9) != 18 || u32(15) !in expectedTime) return null
    val count = u8(23)
    if (count > 4 || u8(22) !in 20..250) return null
    val ticks = List(count) { u16(24 + it * 2) }
    if (ticks.any { it == 0 }) return null
    return HistoricalCandidate(u32(11), u32(15), u8(22), ticks, u8(36),
        u8(63).takeIf { it in 0..2 })
}
