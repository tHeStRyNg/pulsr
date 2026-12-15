package org.pulsr

import java.io.ByteArrayOutputStream
import java.time.Instant
import java.util.UUID

// Only authorized read initiators; no historical-result/trim/ack encoder.
internal fun historyCommand(opcode: Int, sequence: Int): ByteArray {
    require(opcode == 22 || opcode == 96)
    require(sequence in 1..255)
    val bytes = Query.RANGE.packet()
    bytes[9] = sequence.toByte()
    bytes[10] = opcode.toByte()
    val crc = java.util.zip.CRC32().apply { update(bytes,8,4) }.value
    repeat(4) { bytes[12 + it] = (crc shr (8 * it)).toByte() }
    return bytes
}
internal fun historyRequest(sequence: Int = 3) = historyCommand(22,sequence)
internal fun syncModeRequest() = historyCommand(96,3)

internal class Trial(private val started: Long, private val now: Long = Instant.now().epochSecond,
                     private val limitMs: Long = 15000, private val requestSequence: Int = 3) {
    private val buffers = mutableMapOf<UUID,ByteArray>()
    private val records = ByteArrayOutputStream()
    private val versions = sortedSetOf<Int>()
    private val samples = mutableListOf<HistoricalCandidate>()
    private var bytes = 0
    private var opened = false
    private var sent = false
    private var accepted = false
    private var count = 0
    var reason: String? = null
        private set

    fun finish(message: String) { if (reason == null) reason = message }
    fun expired(time: Long): Boolean {
        if (time - started >= limitMs) finish("Time limit")
        return reason != null
    }

    fun request(time: Long): ByteArray? {
        if (expired(time) || sent) return null
        sent = true
        return historyRequest(requestSequence)
    }

    fun receive(channel: UUID, chunk: ByteArray, time: Long) {
        if (expired(time) || !sent) return
        if (chunk.size > 65536 - bytes) return finish("Byte limit")
        bytes += chunk.size
        val data = (buffers[channel] ?: byteArrayOf()) + chunk
        var i = 0
        while (data.size - i >= 8) {
            val n = ((data[i+2].toInt() and 255) or ((data[i+3].toInt() and 255) shl 8)) + 8
            if (data[i].toInt() and 255 != 170 || data[i+1].toInt() != 1 ||
                n !in 16..4096 || n % 4 != 0) return finish("Unknown framing")
            if (data.size - i < n) break
            val frame = data.copyOfRange(i,i+n)
            if (!formatOneValid(frame)) return finish("Invalid checksum")
            when (frame[8].toInt() and 255) {
                36 -> if (n >= 20 && frame[10].toInt() == 22 && (frame[11].toInt() and 255) == requestSequence) {
                    when (frame[12].toInt()) {
                        1 -> accepted = true
                        2 -> Unit
                        else -> return finish("Request refused")
                    }
                }
                49,56 -> when (frame[10].toInt()) {
                    1 -> if (opened) return finish("Repeated start") else opened = true
                    2 -> return finish("Chunk end")
                    3 -> return finish("Transfer complete")
                    else -> return finish("Unknown marker")
                }
                47 -> {
                    if (!opened) return finish("Record before start")
                    count++
                    versions.add(frame[9].toInt() and 255)
                    records.write(frame)
                    inspectHistory(frame, (now-7*86400)..(now+15))?.let { samples.add(it) }
                }
                48,50 -> Unit // Neither event nor console content is saved.
                else -> return finish("Unsupported frame")
            }
            i += n
        }
        buffers[channel] = data.copyOfRange(i,data.size)
        if (bytes == 65536) finish("Byte limit")
    }

    fun archive() = records.toByteArray()
    fun candidates() = samples.toList()
    fun report() = listOf(
        "History trial · " + (reason ?: "Running"),
        "Request issued = $sent · acceptance seen = $accepted · start seen = $opened",
        "Bytes received = $bytes · record frames = $count",
        "Layouts = " + versions.joinToString().ifEmpty { "none" },
        "Recent layout 18 candidates = " + samples.size,
        "No history acknowledgement sent. No scores imported."
    ).joinToString("\n")
}

// Re-open only the bounded private archive. Exclude duplicate or ambiguous timestamps.
internal fun trialPreview(bytes: ByteArray, now: Long) =
    archiveFields(bytes,now).mapNotNull { it.cardiac }

internal fun archiveFields(bytes: ByteArray, now: Long): List<ArchiveFields> {
    if (bytes.size > 65536) return emptyList()
    val reader = FrameReader()
    val rows = bytes.asList().chunked(1024).flatMap { reader.feed(it.toByteArray()) }
        .mapNotNull { inspectFields(it, (now-7*86400)..(now+15)) }.distinct()
    val byIndex = rows.groupingBy { it.index }.eachCount()
    val byTime = rows.groupingBy { it.second }.eachCount()
    return rows.filter { byIndex[it.index] == 1 && byTime[it.second] == 1 }.sortedBy { it.second }
}
