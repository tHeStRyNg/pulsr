package org.pulsr

import java.time.Instant
import java.util.UUID

// One permission-consuming manual test. Commands: 96 then 22. Never 23/25/97/clock/reset.
internal class SyncTrial(started: Long, private val responseChannel: UUID,
                         now: Long = Instant.now().epochSecond) {
    private val capture = Trial(started, now, limitMs = 30000, requestSequence = 4)
    private val replies = FrameReader()
    private enum class Phase { READY, SYNC_QUEUED, SYNC_WRITTEN, HISTORY_QUEUED, HISTORY_WRITTEN }
    private var phase = Phase.READY
    private var syncConfirmedAt = -1L
    private var syncAccepted = false
    private var syncRefused = false
    var reason: String? = null
        private set

    fun syncRequest(time: Long): ByteArray? {
        if (expired(time) || phase != Phase.READY) return null
        phase = Phase.SYNC_QUEUED
        return syncModeRequest()
    }

    fun syncWritten(code: Int, time: Long): Boolean {
        if (phase != Phase.SYNC_QUEUED || expired(time)) return false
        if (code != 0) { finish("Sync write failed · GATT $code"); return false }
        phase = Phase.SYNC_WRITTEN
        syncConfirmedAt = time
        return true
    }

    fun historyRequest(time: Long): ByteArray? {
        if (expired(time) || phase != Phase.SYNC_WRITTEN || time - syncConfirmedAt < 500 || syncRefused)
            return null
        val command = capture.request(time) ?: return null
        phase = Phase.HISTORY_QUEUED
        return command
    }

    fun historyWritten(code: Int, time: Long): Boolean {
        if (phase != Phase.HISTORY_QUEUED || expired(time)) return false
        if (code != 0) { finish("History write failed · GATT $code"); return false }
        phase = Phase.HISTORY_WRITTEN
        return true
    }

    val waitingForSyncWrite get() = phase == Phase.SYNC_QUEUED
    val waitingForHistoryWrite get() = phase == Phase.HISTORY_QUEUED

    fun receive(channel: UUID, data: ByteArray, time: Long) {
        if (expired(time)) return
        if (channel == responseChannel) {
            replies.feed(data).forEach { frame ->
                if (frame.size >= 20 && frame[8].toInt() == 36 &&
                    (frame[10].toInt() and 255) == 96 && (frame[11].toInt() and 255) == 3) {
                    when (frame[12].toInt() and 255) {
                        1 -> syncAccepted = true
                        2 -> Unit // Pending does not establish acceptance.
                        else -> { syncRefused = true; finish("Sync command refused") }
                    }
                }
            }
        }
        if (phase == Phase.HISTORY_QUEUED || phase == Phase.HISTORY_WRITTEN) {
            capture.receive(channel,data,time)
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
    fun report() = listOf(
        "SYNC-09 · " + (reason ?: "Running"),
        "Sync 96 sent = ${phase != Phase.READY} · GATT confirmed = ${syncConfirmedAt >= 0} · WHOOP accepted = $syncAccepted · refused = $syncRefused",
        "History 22 sent = ${phase == Phase.HISTORY_QUEUED || phase == Phase.HISTORY_WRITTEN} · GATT confirmed = ${phase == Phase.HISTORY_WRITTEN}",
        "Single attempt · 30 s cap including setup · 64 KiB phone cap · no ACK, trim, clock or reset."
    ).joinToString("\n") + "\n" + capture.report()
}
