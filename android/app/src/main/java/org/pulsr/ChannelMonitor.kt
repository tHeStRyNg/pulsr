package org.pulsr

import android.bluetooth.BluetoothDevice
import android.os.Build

internal fun bondLabel(state: Int?) = when (state) {
    BluetoothDevice.BOND_BONDED -> "bonded"
    BluetoothDevice.BOND_BONDING -> "bonding"
    BluetoothDevice.BOND_NONE -> "no saved bond"
    else -> "unknown"
}

internal fun encryptionLabel(algorithm: Int?) = when (algorithm) {
    BluetoothDevice.ENCRYPTION_ALGORITHM_AES -> "AES reported"
    BluetoothDevice.ENCRYPTION_ALGORITHM_NONE -> "disabled reported"
    else -> "unknown"
}

// Public API 36.1 is absent from the 36.0 compile SDK. Never infer encryption from bonding.
internal fun linkSecurity(device: BluetoothDevice): String {
    val bond = try { device.bondState } catch (_: SecurityException) { null }
    val algorithm = if (Build.VERSION.SDK_INT >= 36) runCatching {
        val status = BluetoothDevice::class.java.getMethod("getEncryptionStatus",Int::class.javaPrimitiveType)
            .invoke(device,BluetoothDevice.TRANSPORT_LE) ?: return@runCatching null
        status.javaClass.getMethod("getAlgorithm").invoke(status) as? Int
    }.getOrNull() else null
    return "Android · ${bondLabel(bond)} · LE encryption · ${encryptionLabel(algorithm)}"
}

private val roles = mapOf(
    "2A37" to "Heart rate and optional RR",
    "0002" to "Commands to band",
    "0003" to "Command replies",
    "0004" to "Events",
    "0005" to "Data stream",
    "0007" to "Diagnostics / Memfault"
)

// Only labels from a bounded vocabulary leave the parser. One reader per channel and connection.
internal class ChannelMonitor {
    private val readers = mutableMapOf<String,FrameReader>()
    private val totals = linkedMapOf<String,Long>()
    private val events = ArrayDeque<String>()
    private var start = 0L
    private var security = "Android link security unknown"
    private var lastHr: Long? = null
    private var longest = 0L
    private var firstHr = true

    fun connected(at: Long) { start = at }
    fun security(value: String) { security = value }
    private fun event(at: Long, name: String) {
        if (events.size == 24) events.removeFirst()
        events.addLast("+${(at-start).coerceAtLeast(0)} ms · $name")
    }
    private fun count(name: String) { totals[name] = (totals[name] ?: 0L)+1 }
    fun callback(key: String, descriptor: Boolean, status: Int, at: Long) {
        if (key !in roles) return
        val op = if (descriptor) "CCCD" else "write"
        event(at,"$key $op · GATT $status")
        count("$key $op " + if (status == 0) "OK" else "failed")
    }
    fun read(label: String, size: Int, status: Int, at: Long) {
        if (label in listOf("Model","Manufacturer","Firmware","Battery"))
            event(at,"$label read · GATT $status · ${size.coerceAtLeast(0)} B")
    }
    fun notification(key: String, bytes: ByteArray, at: Long) {
        if (key !in roles) return
        if (key == "2A37") {
            if (firstHr) event(at,"2A37 first notification")
            firstHr = false
            lastHr?.let { longest = maxOf(longest,at-it) }
            lastHr = at
            val heart = decode(bytes)
            count(when {
                heart == null -> "2A37 rejected"
                heart.rrMs.isEmpty() -> "2A37 HR only"
                else -> "2A37 HR with RR"
            })
            return
        }
        val reader = readers.getOrPut(key) {
            event(at,"$key first notification · ${bytes.size} B")
            FrameReader()
        }
        for (frame in reader.feed(bytes)) {
            val kind = when (frame[8].toInt() and 255) {
                36 -> when (frame[10].toInt() and 255) {
                    145 -> "hello reply"
                    34 -> "range reply"
                    22 -> "history reply"
                    else -> "other reply"
                }
                40 -> "live data"
                43 -> "raw stream"
                47 -> when (val layout = frame[9].toInt() and 255) {
                    18,20,21,22,26 -> "history R$layout"
                    else -> "history other layout"
                }
                48 -> "event"
                49,56 -> "metadata"
                50 -> "console"
                51 -> "live motion"
                52 -> "historical motion"
                else -> "other type"
            }
            val label = "$key $kind"
            count(label)
            if (totals[label] == 1L || kind.endsWith("reply")) event(at,"$label · ${frame.size} B")
        }
    }
    fun report() = buildString {
        appendLine(security)
        appendLine("Expected roles · community mapping")
        roles.forEach { (id,role) -> appendLine("$id · $role") }
        appendLine("Observed callbacks and checksum-valid vendor frames")
        if (totals.isEmpty()) appendLine("None yet")
        totals.forEach { (label,n) -> appendLine("$label × $n") }
        if (longest > 0) appendLine("Longest HR notification gap · $longest ms")
        appendLine("Recent milestones · since connection")
        append(events.joinToString("\n"))
    }.trimEnd()
}
