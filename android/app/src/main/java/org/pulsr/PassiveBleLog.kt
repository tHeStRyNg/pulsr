package org.pulsr

import android.content.ContentValues
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.OutputStreamWriter
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The only exported data are protocol metadata, NOT raw sensor payloads, names, MACs or tokens. */
internal class PassiveBleDecoder {
    private val fragments = mutableMapOf<String, ByteArray>()
    private val vendor = "fd4b000"
    private fun hex(n: Int) = "0x" + (n and 255).toString(16).uppercase().padStart(2, '0')
    private fun key(id: UUID): String {
        val s = id.toString().lowercase()
        return if (s.startsWith(vendor) && s.endsWith("-cce1-4033-93ce-002d5875f58a"))
            s.substring(4,8).uppercase()
        else if (s.startsWith("00002a37-")) "2A37" else "OTHER"
    }

    fun received(id: UUID, bytes: ByteArray): List<String> {
        val channel = key(id)
        if (channel == "2A37") return listOf("HR_NOTIFY channel=2A37 bytes=${bytes.size} payload=REDACTED")
        if (channel !in setOf("0003","0004","0005","0007")) return emptyList()
        val events = mutableListOf("RX channel=$channel bytes=${bytes.size} payload=REDACTED")
        if (bytes.size > 4096) {
            fragments.remove(channel)
            events.add("FRAME_ERROR channel=$channel excessive_notification_size")
            return events
        }
        val combined = (fragments[channel] ?: byteArrayOf()) + bytes
        if (combined.size > 8192) {
            fragments.remove(channel)
            events.add("FRAME_ERROR channel=$channel buffer_limit")
            return events
        }
        var pos = 0
        var badHeaders = 0
        while (combined.size - pos >= 8) {
            val length = (combined[pos+2].toInt() and 255) or
                ((combined[pos+3].toInt() and 255) shl 8)
            val size = length + 8
            val isHeader = (combined[pos].toInt() and 255) == 0xaa &&
                (combined[pos+1].toInt() and 255) == 1 &&
                length >= 8 && length % 4 == 0 && size <= 4096 &&
                headerCrc(combined,pos).let {
                    it.toByte() == combined[pos+6] && (it ushr 8).toByte() == combined[pos+7]
                }
            if (!isHeader) {
                badHeaders++
                pos++
                continue
            }
            if (combined.size - pos < size) break
            val frame = combined.copyOfRange(pos,pos+size)
            if (!formatOneValid(frame)) {
                events.add("FRAME_ERROR channel=$channel size=$size crc32=BAD")
                pos++
                continue
            }
            val type = frame[8].toInt() and 255
            val seq = frame[9].toInt() and 255
            val r = "FRAME channel=$channel size=$size crc16=OK crc32=OK " +
                "type=${hex(type)} seq_at_9=${hex(seq)}"
            events.add(when (type) {
                36 -> r + " COMMAND_RESPONSE cmd_at_10=${hex(frame[10].toInt())} " +
                    "field11=${hex(frame[11].toInt())} field12=${hex(frame[12].toInt())} " +
                    "note=result_code_mapping_unverified_for_this_firmware body=REDACTED"
                47 -> r + " HISTORY_RECORD version=${hex(frame[9].toInt())} body=REDACTED"
                48 -> r + " EVENT code_at_10=${hex(frame[10].toInt())} body=REDACTED"
                49,56 -> r + " HISTORY_MARKER field10=${hex(frame[10].toInt())} body=REDACTED"
                else -> r + " OTHER_TYPE body=REDACTED"
            })
            pos += size
        }
        if (badHeaders > 0)
            events.add("FRAME_WARNING channel=$channel skipped_invalid_header_bytes=$badHeaders")
        fragments[channel] = combined.copyOfRange(pos,combined.size)
        return events
    }

    fun clear() = fragments.clear()
}

/**
 * Nonblocking, bounded, private stdout-style structured trace. Every line is mirrored
 * to Android logcat; the actual file is written sequentially on a worker thread.
 * No record payload, user ID, BLE MAC, session token, or health reading is recorded.
 */
internal class PassiveBleLog(private val context: Context) {
    val file = File(context.noBackupFilesDir,"ble-protocol-debug.log")
    private val worker = Executors.newSingleThreadExecutor()
    private val writer = file.outputStream().bufferedWriter(Charsets.UTF_8)
    private val decoder = PassiveBleDecoder()
    private val main = Handler(Looper.getMainLooper())
    private val epoch = android.os.SystemClock.elapsedRealtime()
    private var closed = false
    private var queued = 0
    private val limitLines = 20000
    private val limitBytes = 2 * 1024 * 1024

    init {
        log("TRACE_BEGIN version=${BuildConfig.VERSION_NAME} format=2 capture=passive-only " +
            "vendor_commands=NONE cccd_enables=manual privacy=payloads_redacted")
        log("PROTOCOL offset_9=sequence offset_10=command_or_event; field_11_and_12=RAW_NOT_INTERPRETED")
    }

    fun log(event: String) {
        if (closed || queued >= limitLines) return
        queued++
        val clean = event.replace("\r"," ").replace("\n"," ").take(460)
        val line = "${Instant.now()} elapsed_ms=${android.os.SystemClock.elapsedRealtime()-epoch} $clean"
        worker.execute {
            try {
                if (file.length() < limitBytes) {
                    writer.appendLine(line)
                    writer.flush()
                    Log.d("EPOCH_BLE",line)
                }
            } catch (_: Exception) { /* A failed local write must never trigger BLE commands. */ }
        }
    }

    fun received(uuid: UUID, packet: ByteArray) =
        decoder.received(uuid,packet).forEach(::log)

    fun finish(why: String, after: () -> Unit) {
        if (closed) return
        log("TRACE_END reason=${why.take(100)}")
        closed = true
        worker.execute {
            try {
                writer.flush()
                writer.close()
            } catch (_: Exception) { }
            main.post(after)
        }
        worker.shutdown()
        decoder.clear()
    }

    companion object {
        suspend fun saveToDownloads(context: Context): String = withContext(Dispatchers.IO) {
            val file = File(context.noBackupFilesDir,"ble-protocol-debug.log")
            if (!file.isFile || file.length() == 0L) error("No completed BLE debug log exists")
            val label = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
                .withZone(ZoneOffset.UTC).format(Instant.now())
            val filename = "EPOCH-WHOOP5-BLE-$label.log"
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values)
                ?: error("Cannot create Downloads file")
            try {
                val stream = resolver.openOutputStream(uri) ?: error("Downloads output unavailable")
                stream.use { output -> file.inputStream().use { input -> input.copyTo(output) } }
                val ready = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING,0) }
                check(resolver.update(uri,ready,null,null) == 1) { "Could not finalize Downloads file" }
                filename
            } catch (error: Exception) {
                runCatching { resolver.delete(uri,null,null) }
                throw error
            }
        }
    }
}
