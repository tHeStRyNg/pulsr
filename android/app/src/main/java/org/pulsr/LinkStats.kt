package org.pulsr

import java.util.UUID

// Per-link accounting. Only aggregate metadata is included in the report.
internal class LinkStats {
    private val monitor = ChannelMonitor()
    // Only operations initiated by EPOCH on this specific GATT link can be confirmed.
    private class SubscriptionState {
        var confirmed: Boolean? = null
        var pending: Boolean? = null
        var issue: String? = null
        fun label(): String = when {
            pending != null -> "${if (pending == true) "enable" else "disable"} queued · awaiting GATT callback"
            issue != null -> issue!! + when (confirmed) {
                true -> " · previous enabled confirmation"
                false -> " · previous disabled confirmation"
                null -> ""
            }
            confirmed == true -> "enabled confirmed"
            confirmed == false -> "disabled confirmed"
            else -> "not requested by EPOCH"
        }
    }
    private val subscriptions = listOf("2A37","0003","0004","0005","0007")
        .associateWith { SubscriptionState() }
    fun security(value: String) = monitor.security(value)
    fun callback(id: UUID, descriptor: Boolean, status: Int, at: Long) {
        val key = keys[id] ?: return
        monitor.callback(key,descriptor,status,at)
        if (descriptor) subscriptions[key]?.let { state ->
            val expected = state.pending
            if (expected == null) state.issue = "unmatched CCCD callback · GATT $status"
            else if (status == 0) {
                state.confirmed = expected
                state.issue = null
            } else state.issue = "${if (expected) "enable" else "disable"} failed · GATT $status"
            state.pending = null
        }
    }

    fun notificationRequest(id: UUID, enable: Boolean, queued: Boolean) {
        val state = subscriptions[keys[id]] ?: return
        state.pending = if (queued) enable else null
        state.issue = if (queued) null else "${if (enable) "enable" else "disable"} not queued by Android"
    }
    fun read(label: String, size: Int, status: Int, at: Long) = monitor.read(label,size,status,at)
    fun notification(id: UUID, bytes: ByteArray, at: Long) {
        val key = keys[id] ?: return
        received(id,bytes.size,at)
        monitor.notification(key,bytes,at)
    }
    private class Traffic {
        var count = 0L
        var bytes = 0L
        var largest = 0
        var first: Long? = null
    }

    private val keys = listOf(2,3,4,5,7).associate {
        UUID.fromString("fd4b000$it-cce1-4033-93ce-002d5875f58a") to "000$it"
    } + (UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb") to "2A37")
    private val traffic = keys.values.associateWith { Traffic() }
    private val properties = mutableMapOf<String,String>()
    private var start: Long? = null
    private var mtu: Int? = null
    private var result = "not requested"

    fun connected(at: Long) { start = at; monitor.connected(at) }
    fun discovered(id: UUID, flags: Int, descriptor: Boolean) {
        val key = keys[id] ?: return
        properties[key] = listOf(2 to "read",4 to "write-no-response",8 to "write",
            16 to "notify",32 to "indicate").filter { flags and it.first != 0 }
            .joinToString(",") { it.second }.ifEmpty { "other" } + if (descriptor) "+CCCD" else ""
    }
    fun received(id: UUID, size: Int, at: Long) {
        val row = traffic[keys[id]] ?: return
        if (size < 0) return
        row.count++
        row.bytes += size
        row.largest = maxOf(row.largest,size)
        if (row.first == null) row.first = start?.let { (at-it).coerceAtLeast(0) }
    }
    fun requested(queued: Boolean) { result = if (queued) "queued" else "rejected locally" }
    fun negotiated(value: Int, status: Int) {
        if (status == 0 && value in 23..517) {
            mtu = value
            result = "reported"
        } else result = "callback error $status"
    }
    fun summary() = buildString {
        appendLine("Current link · ATT MTU = ${mtu ?: "unknown"} ($result)")
        appendLine("Channel · properties · notifications / bytes / largest · first ms after connect")
        traffic.forEach { (key,v) ->
            appendLine("$key · ${properties[key] ?: "not observed"} · ${v.count} / ${v.bytes} / ${v.largest} · ${v.first ?: "—"}")
        }
        appendLine("CCCD state · only EPOCH-initiated operations on this connection")
        subscriptions.forEach { (key,state) -> appendLine("$key · ${state.label()}") }
        appendLine("A present CCCD is not an enabled subscription. Zero notifications do not prove absent records.")
        appendLine("Only traffic delivered to EPOCH. Zero does not imply an empty bracelet.")
        if (traffic.none { (key,v) -> key != "2A37" && v.count > 0 })
            appendLine("No vendor notifications received on this link.")
        append(monitor.report())
    }
}
