package org.pulsr

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

// Deliberately no generic command encoder, transfer request or acknowledgement.
internal enum class Query(val origin: Int, private val command: Int, private val revision: Int) {
    HELLO(1,145,1), RANGE(2,34,0);

    fun packet(): ByteArray {
        val buffer = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put(0xaa.toByte()).put(1).putShort(8).put(0).put(1)
        buffer.putShort(headerCrc(buffer.array(),0).toShort())
        buffer.put(35).put(origin.toByte()).put(command.toByte()).put(revision.toByte())
        buffer.putInt(CRC32().apply { update(buffer.array(),8,4) }.value.toInt())
        return buffer.array()
    }
}

internal interface RangePort {
    fun notifications(enable: Boolean): Boolean
    fun send(query: Query): Boolean
    fun detach()
}

internal data class ProbeView(val message: String, val summary: RangeReply.Summary? = null,
                              val running: Boolean = false)

// Single-use. Events arrive on Radio's main queue. A reply can beat the Android write callback.
internal class StorageProbe(private val port: RangePort, private val show: (ProbeView) -> Unit) {
    private enum class Phase { NEW, ENABLING, HELLO, RANGE, CLEANUP, DONE }
    private var phase = Phase.NEW
    private var writePending = false
    private var helloAccepted = false
    private var result: ProbeView? = null
    private val reader = FrameReader()

    fun start() {
        if (phase != Phase.NEW) return
        phase = Phase.ENABLING
        show(ProbeView("Enabling command responses…",running = true))
        if (!port.notifications(true)) finish("Response subscription rejected")
    }

    fun subscribed(code: Int) {
        when (phase) {
            Phase.ENABLING -> if (code == 0) send(Query.HELLO) else finish("Subscription failed · GATT $code")
            Phase.CLEANUP -> complete(code == 0)
            else -> Unit
        }
    }

    private fun send(query: Query) {
        phase = if (query == Query.HELLO) Phase.HELLO else Phase.RANGE
        show(ProbeView(if (phase == Phase.HELLO) "Waiting for handshake…" else "Waiting for storage range…",
            running = true))
        writePending = true
        if (!port.send(query)) written(-1)
    }

    fun written(code: Int) {
        if (!writePending) return
        writePending = false
        if (code != 0) {
            result = null
            finish("Query failed · GATT $code")
        } else if (result != null) cleanup()
        else if (phase == Phase.HELLO && helloAccepted) send(Query.RANGE)
    }

    fun receive(chunk: ByteArray) {
        if (phase != Phase.HELLO && phase != Phase.RANGE) return
        val initial = phase
        for (frame in reader.feed(chunk)) {
            if (phase != initial || result != null) break
            if (phase == Phase.HELLO) {
                if (frame.size < 20 || frame[8].toInt() != 36 ||
                    (frame[10].toInt() and 255) != 145 || frame[11].toInt() != Query.HELLO.origin) continue
                when (val code = frame[12].toInt() and 255) {
                    2 -> continue
                    1 -> {
                        if (frame.size != 124 || frame[13].toInt() != 1) {
                            finish("Unrecognized handshake layout")
                            return
                        }
                        helloAccepted = true
                        reader.reset()
                        if (!writePending) send(Query.RANGE)
                        return
                    }
                    else -> finish("Handshake refused · result $code")
                }
            } else when (val reply = rangeReply(frame, Query.RANGE.origin)) {
                null, RangeReply.Waiting -> Unit
                is RangeReply.Summary -> finish("Strap reported storage metadata",reply)
                is RangeReply.Refused -> finish("Range refused · result ${reply.code}")
                RangeReply.UnknownLayout -> finish("Unrecognized storage layout")
            }
        }
    }

    private fun finish(message: String, summary: RangeReply.Summary? = null) {
        result = ProbeView(message,summary)
        if (phase == Phase.ENABLING) complete(true)
        else if (!writePending) cleanup()
    }

    private fun cleanup() {
        phase = Phase.CLEANUP
        if (!port.notifications(false)) complete(false)
    }

    private fun complete(clean: Boolean) {
        if (phase == Phase.DONE) return
        phase = Phase.DONE
        writePending = false
        reader.reset()
        port.detach()
        val view = result ?: ProbeView("Probe ended without a range")
        show(if (clean) view else view.copy(message = view.message + " · cleanup unconfirmed, disconnect"))
    }

    fun timeout() {
        when (phase) {
            Phase.DONE, Phase.NEW -> return
            Phase.CLEANUP -> complete(false)
            Phase.ENABLING -> {
                result = ProbeView("Response subscription timed out")
                complete(false)
            }
            else -> {
                val message = if (phase == Phase.HELLO) "Handshake timed out" else "Storage query timed out"
                result = ProbeView(message)
                if (writePending) complete(false) else cleanup()
            }
        }
    }

    fun disconnect() {
        phase = Phase.DONE
        writePending = false
        reader.reset()
    }
}

// One in-memory baseline per process. Only compare successive checks of the same BLE identity.
internal data class StorageReading(val data: RangeReply.Summary, val elapsed: Long)
internal data class StorageChange(val seconds: Long, val recordDelta: Long,
                                  val positionChanged: Boolean, val trimChanged: Boolean)

internal fun storageChange(before: StorageReading?, after: StorageReading): StorageChange? {
    if (before == null || before.data.capacityPages != after.data.capacityPages ||
        after.elapsed <= before.elapsed) return null
    return StorageChange(
        (after.elapsed - before.elapsed) / 1000,
        after.data.estimatedRecords - before.data.estimatedRecords,
        before.data.writePage != after.data.writePage || before.data.wraps != after.data.wraps,
        before.data.trimPage != after.data.trimPage
    )
}

// Relative GATT timing for this app only. Other clients and strap state are unknown.
internal class RangeTiming {
    private var baseline: Long? = null
    private var lost: Long? = null
    private var total = 0L
    var priorGapMs: Long? = null
        private set

    fun clear() {
        baseline = null
        lost = null
        total = 0
        priorGapMs = null
    }

    fun released(now: Long) {
        if (baseline != null && lost == null) lost = now
    }

    fun connected(now: Long) {
        lost?.let { total += now - it }
        lost = null
    }

    fun snapshot(now: Long, comparable: Boolean) {
        priorGapMs = if (comparable && baseline != null && lost == null) total else null
        baseline = now
        total = 0
        lost = null
    }

    fun age(now: Long) = baseline?.let { (now - it).takeIf { age -> age >= 0 } }
}
