package org.pulsr

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

private fun frameSize(data: ByteArray, start: Int): Int? {
    if (data[start].toInt() and 255 != 0xaa || data[start+1].toInt() != 1) return null
    val length = (data[start+2].toInt() and 255) or ((data[start+3].toInt() and 255) shl 8)
    if (length < 8 || length % 4 != 0) return null
    var crc = 0xffff
    for (i in start until start + 6) {
        crc = crc xor (data[i].toInt() and 255)
        repeat(8) { crc = (crc ushr 1) xor (if (crc and 1 == 1) 0xa001 else 0) }
    }
    if (crc.toByte() != data[start+6] || (crc ushr 8).toByte() != data[start+7]) return null
    return length + 8
}

internal fun formatOneValid(data: ByteArray): Boolean {
    if (data.size < 16 || frameSize(data,0) != data.size) return false
    val trailer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getInt(data.size-4)
    return CRC32().apply { update(data,8,data.size-12) }.value.toInt() == trailer
}

// One instance per link and characteristic. Never join fragments across connections.
internal class FrameReader {
    private var remainder = byteArrayOf()
    fun reset() { remainder = byteArrayOf() }

    fun feed(chunk: ByteArray): List<ByteArray> {
        if (chunk.size > MAX) {
            reset()
            return emptyList()
        }
        val data = remainder + chunk
        var pos = 0
        val frames = mutableListOf<ByteArray>()
        while (data.size - pos >= 8) {
            val size = frameSize(data,pos)
            if (size == null || size > MAX) {
                pos++
                continue
            }
            if (data.size - pos < size) break
            val frame = data.copyOfRange(pos,pos+size)
            if (formatOneValid(frame)) {
                frames.add(frame)
                pos += size
            } else pos++
        }
        remainder = data.copyOfRange(pos,data.size)
        return frames
    }

    private companion object { const val MAX = 4096 }
}

internal sealed interface RangeReply {
    data object Waiting : RangeReply
    data class Refused(val code: Int) : RangeReply
    data object UnknownLayout : RangeReply
    data class Summary(val capacityPages: Long, val estimatedRecords: Long) : RangeReply
}

// 50.42.1.0 community profile. Zero is an estimate, not evidence of an empty device.
internal fun rangeReply(frame: ByteArray, origin: Int): RangeReply? {
    if (frame.size < 20 || !formatOneValid(frame) || frame[8].toInt() != 36 ||
        frame[10].toInt() != 34 || (frame[11].toInt() and 255) != origin) return null
    return when (val code = frame[12].toInt() and 255) {
        2 -> RangeReply.Waiting
        1 -> {
            if (frame.size != 84 || frame[13].toInt() != 1) return RangeReply.UnknownLayout
            val bytes = ByteBuffer.wrap(frame).order(ByteOrder.LITTLE_ENDIAN)
            val capacity = bytes.getInt(34).toLong() and 0xffffffffL
            val records = bytes.getInt(38).toLong() and 0xffffffffL
            if (capacity == 0L || capacity == 0xffffffffL || records == 0xffffffffL)
                RangeReply.UnknownLayout else RangeReply.Summary(capacity, records)
        }
        else -> RangeReply.Refused(code)
    }
}
