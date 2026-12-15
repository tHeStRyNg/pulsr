package org.pulsr

import java.time.Instant
import java.util.Locale
import java.util.UUID

/**
 * Bounded history trial response accounting. This class DOES NOT grant a new trial:
 * Radio's persisted history-sync-trial-09 one-shot flag remains authoritative.
 *
 * Command allowlist remains 96 then 22 (in Trial.kt); NO ACK (23), trim,
 * clock, reset, firmware or mode-exit commands are introduced here.
 */
internal class SyncTrial(
    started: Long,
    private val responseChannel: UUID,
    now: Long = Instant.now().epochSecond
) {
    private val capture = Trial(started, now, limitMs = 30000, requestSequence = 4)
    private val replies = FrameReader()

    private enum class Phase { READY, SYNC_QUEUED, SYNC_WRITTEN, HISTORY_QUEUED, HISTORY_WRITTEN }
    private var phase = Phase.READY
    private var syncWriteCallbackAt = -1L
    private var syncWriteStatus: Int? = null
    private var syncResponseAt = -1L
    private var syncResponseCode: Int? = null
    private var pendingResponses = 0
    private var syncResponseBeforeCallback = false
    private var historyWriteStatus: Int? = null
    var reason: String? = null
        private set

    fun syncRequest(time: Long): ByteArray? {
        if (expired(time) || phase != Phase.READY) return null
        phase = Phase.SYNC_QUEUED
        return syncModeRequest()
    }

    fun syncWritten(code: Int, time: Long): Boolean {
        if (phase != Phase.SYNC_QUEUED || expired(time)) return false
        syncWriteStatus = code
        syncWriteCallbackAt = time
        if (code != 0) {
            finish("Sync 96 write failed · Android GATT $code")
            return false
        }
        phase = Phase.SYNC_WRITTEN
        return true
    }

    /** Never send history just because Android accepted the 96 write. */
    fun canSendHistory(time: Long): Boolean =
        !expired(time) && phase == Phase.SYNC_WRITTEN && syncWriteStatus == 0 &&
            syncResponseCode == 1 && time - syncWriteCallbackAt >= 500

    fun historyRequest(time: Long): ByteArray? {
        if (!canSendHistory(time)) return null
        val command = capture.request(time) ?: return null
        phase = Phase.HISTORY_QUEUED
        return command
    }

    fun historyWritten(code: Int, time: Long): Boolean {
        if (phase != Phase.HISTORY_QUEUED || expired(time)) return false
        historyWriteStatus = code
        if (code != 0) {
            finish("History 22 write failed · Android GATT $code")
            return false
        }
        phase = Phase.HISTORY_WRITTEN
        return true
    }

    val waitingForSyncWrite get() = phase == Phase.SYNC_QUEUED
    val waitingForHistoryWrite get() = phase == Phase.HISTORY_QUEUED

    fun receive(channel: UUID, data: ByteArray, time: Long) {
        if (expired(time)) return
        if (channel == responseChannel) {
            // FrameReader verifies CRC and supports split notifications. We only
            // interpret a matching opcode/sequence on the expected reply channel.
            for (frame in replies.feed(data)) {
                if (frame.size < 20 || (frame[8].toInt() and 255) != 36 ||
                    (frame[10].toInt() and 255) != 96 ||
                    (frame[11].toInt() and 255) != 3) continue
                val status = frame[12].toInt() and 255
                if (syncResponseAt < 0) {
                    syncResponseAt = time
                    syncResponseBeforeCallback = syncWriteCallbackAt < 0
                }
                if (status == 2) {
                    pendingResponses++
                    continue // PENDING is neither success nor refusal.
                }
                syncResponseCode = status
                if (status != 1) {
                    val meaning = when (status) {
                        0 -> "failure"
                        3 -> "unsupported"
                        else -> "unknown status"
                    }
                    finish("Sync 96 returned $meaning (${hex(status)})")
                }
            }
        }
        if (reason == null && (phase == Phase.HISTORY_QUEUED || phase == Phase.HISTORY_WRITTEN)) {
            capture.receive(channel, data, time)
            capture.reason?.let(::finish)
        }
    }

    fun finish(message: String) {
        if (reason == null) reason = message
        capture.finish(message)
    }

    fun expired(time: Long): Boolean {
        if (capture.expired(time)) capture.reason?.let(::finish)
        return reason != null
    }

    fun archive() = capture.archive()

    private fun hex(value: Int) = String.format(Locale.ROOT, "0x%02X", value)
    private fun responseDescription() = when (val status = syncResponseCode) {
        null -> if (pendingResponses > 0) "pending only" else "not observed"
        1 -> "${hex(status)} (success)"
        0 -> "${hex(status)} (failure)"
        3 -> "${hex(status)} (unsupported)"
        else -> "${hex(status)} (unrecognized)"
    }

    fun report() = listOf(
        "SYNC-09 · " + (reason ?: "Running"),
        "Sync 96 queued = ${phase != Phase.READY}",
        "Android GATT write callback = " + when (val code = syncWriteStatus) {
            null -> "not observed"
            0 -> "success"
            else -> "failure ($code)"
        },
        "WHOOP 96 result = ${responseDescription()} · pending replies = $pendingResponses",
        "WHOOP reply preceded GATT callback = $syncResponseBeforeCallback",
        "History 22 queued = ${phase == Phase.HISTORY_QUEUED || phase == Phase.HISTORY_WRITTEN} · " +
            "GATT write callback = " + when (val code = historyWriteStatus) {
                null -> "not observed"
                0 -> "success"
                else -> "failure ($code)"
            },
        "Same one-shot authorization · 30 seconds · 64 KiB · no ACK, trim, clock or reset."
    ).joinToString("\n") + "\n" + capture.report()
}
