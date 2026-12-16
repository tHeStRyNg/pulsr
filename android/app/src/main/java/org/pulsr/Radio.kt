@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
package org.pulsr

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.*
import androidx.compose.runtime.*
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow

private fun sig(short: String) = UUID.fromString("0000$short-0000-1000-8000-00805f9b34fb")
private val whoop = UUID.fromString("fd4b0001-cce1-4033-93ce-002d5875f58a")
private val labels = mapOf(sig("2a29") to "Manufacturer", sig("2a24") to "Model",
    sig("2a26") to "Firmware", sig("2a19") to "Battery")

data class Candidate(val device: BluetoothDevice, val name: String, val rssi: Int, val hint: Boolean)

// Permission gate in MainActivity. Marshal all callbacks onto one queue.
@SuppressLint("MissingPermission")
class Radio(private val context: Context, private val persist: (Observation) -> Unit) : BiometricDataSource {
    override val latest = MutableStateFlow<Observation?>(null)
    private var sessionStats = Session()
    var trace by mutableStateOf(emptyList<Point>())
        private set
    var averages by mutableStateOf(emptyList<Double>())
        private set
    val devices = mutableStateMapOf<BluetoothDevice, Candidate>()
    val info = mutableStateMapOf<String, String>()
    var services by mutableStateOf(emptyList<String>())
        private set
    var status by mutableStateOf("Scan with your strap nearby")
        private set
    var scanning by mutableStateOf(false)
        private set
    var selected by mutableStateOf<String?>(null)
        private set
    private val main = Handler(Looper.getMainLooper())
    private var scan: ScanCallback? = null
    private var scanner: BluetoothLeScanner? = null
    private var gatt: BluetoothGatt? = null
    private var session = ""
    private var hr: BluetoothGattCharacteristic? = null
    private val reads = ArrayDeque<BluetoothGattCharacteristic>()
    private var target: Candidate? = null
    private var stopped: (() -> Unit)? = null
    private var failures = 0
    var retries by mutableIntStateOf(0)
        private set
    var advertisedSensors by mutableStateOf(emptySet<String>())
        private set
    internal val recovery = RecoveryStats()
    private val silence = Runnable { retry("No HR packets for 45 seconds") }
    internal var probePort by mutableStateOf<ProbeTransport?>(null)
        private set
    internal var probeView by mutableStateOf<ProbeView?>(null)
        private set
    private var previous: StorageReading? = null
    private var previousDevice: BluetoothDevice? = null
    internal var change by mutableStateOf<StorageChange?>(null)
        private set

    internal val timing = RangeTiming()
    private var stats = LinkStats()
    internal var linkSummary by mutableStateOf("")
        private set
    internal var lastLink by mutableStateOf("")
        private set

    // Explicit user opt-in, read-only vendor notification tracing. CCCD writes
    // enable subscriptions; no WHOOP commands are issued by this mode.
    private var bleDebug: PassiveBleLog? = null
    private var debugChannels = emptyList<BluetoothGattCharacteristic>()
    private var debugEnabling = 0
    private var debugSettingUp = false
    internal var debugLogging by mutableStateOf(false)
        private set
    internal var debugReady by mutableStateOf(
        java.io.File(context.noBackupFilesDir,"ble-protocol-debug.log").exists())
        private set
    internal var debugStatus by mutableStateOf("Passive BLE trace is off")
        private set
    internal var debugNotifications by mutableIntStateOf(0)
        private set
    private val debugTimeout = Runnable {
        if (debugLogging) close("Passive BLE trace stopped at 10-minute limit")
    }

    internal suspend fun saveDebugToDownloads() = PassiveBleLog.saveToDownloads(context)

    internal fun startPassiveDebug() {
        val link = gatt ?: return
        if (debugLogging || trial != null || syncTrial != null ||
            sizePending || probeView?.running == true || probePort == null ||
            info["Firmware"] != "50.44.1.0") {
            debugStatus = "Connect supported WHOOP and finish any range analysis first."
            return
        }
        val service = link.getService(whoop) ?: return
        val found = listOf(3,4,5,7).mapNotNull { number ->
            service.getCharacteristic(
                UUID.fromString("fd4b000$number-cce1-4033-93ce-002d5875f58a")
            )?.takeIf { it.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0 &&
                it.getDescriptor(sig("2902")) != null }
        }
        if (found.size != 4) {
            debugStatus = "Missing a notification channel. No subscriptions requested."
            return
        }
        val recording = runCatching { PassiveBleLog(context) }.getOrElse {
            debugStatus = "Cannot create private BLE trace file."
            return
        }
        bleDebug = recording
        debugChannels = found
        debugEnabling = 0
        debugSettingUp = true
        debugLogging = true
        debugReady = false
        debugNotifications = 0
        debugStatus = "Subscribing to passive vendor notifications…"
        recording.log("DEVICE_PRESENT firmware=50.44.1.0 channels=0003,0004,0005,0007 " +
            "no_vendor_command_writes=TRUE")
        main.postDelayed(debugTimeout,600000)
        advancePassiveDebug(link)
    }

    private fun advancePassiveDebug(link: BluetoothGatt) {
        if (!debugSettingUp || !debugLogging) return
        if (debugEnabling >= debugChannels.size) {
            debugSettingUp = false
            debugStatus = "Recording passive WHOOP notifications (10-minute maximum)"
            bleDebug?.log("CCCD_SETUP_COMPLETE notifications_listening=0003,0004,0005,0007")
            return
        }
        val channel = debugChannels[debugEnabling]
        val descriptor = channel.getDescriptor(sig("2902"))
            ?: return close("Passive trace: missing CCCD")
        val ok = runCatching {
            link.setCharacteristicNotification(channel,true) &&
                if (Build.VERSION.SDK_INT >= 33)
                    link.writeDescriptor(descriptor,
                        BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) ==
                        BluetoothStatusCodes.SUCCESS
                else {
                    descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    link.writeDescriptor(descriptor)
                }
        }.getOrDefault(false)
        stats.notificationRequest(channel.uuid,true,ok)
        bleDebug?.log("CCCD_ENABLE_REQUEST channel=${channel.uuid.toString().substring(4,8)} queued=$ok")
        if (!ok) close("Passive trace: notification subscription rejected")
    }

    internal fun stopPassiveDebug() {
        if (debugLogging) close("Passive trace stopped by user")
    }
    internal fun clearLastLink() { lastLink = "" }
    internal fun refreshSecurity() {
        val link = gatt ?: return
        stats.security(linkSecurity(link.device))
        linkSummary = stats.summary()
    }
    internal var sizePending by mutableStateOf(false)
        private set
    internal var sizeAttempted by mutableStateOf(false)
        private set
    private val sizeTimeout = Runnable {
        if (sizePending) close("Link size check timed out. Reconnect manually.")
    }

    internal fun checkSize(port: ProbeTransport) {
        val link = gatt ?: return
        if (debugLogging || port !== probePort || probe != null || trial != null || sizeAttempted) return
        sizeAttempted = true
        sizePending = runCatching { link.requestMtu(247) }.getOrDefault(false)
        stats.requested(sizePending)
        linkSummary = stats.summary()
        if (sizePending) main.postDelayed(sizeTimeout,10000)
    }


    fun forgetRange() {
        timing.clear()
        previous = null
        previousDevice = null
        change = null
    }

    private var probe: StorageProbe? = null
    private val probeTimeout = Runnable {
        probe?.timeout()
        if (probeView?.running == true) main.postDelayed(thisProbeTimeout(),5000)
    }

    private fun thisProbeTimeout(): Runnable {
        val original = probe
        return Runnable { if (probe === original) original?.timeout() }
    }

    internal fun checkStorage(approved: ProbeTransport) {
        if (sizePending || debugLogging || approved !== probePort || probe != null || gatt == null) return
        val current = StorageProbe(approved) { state ->
            state.summary?.let { summary ->
                val device = target?.device
                val reading = StorageReading(summary,SystemClock.elapsedRealtime())
                change = if (device != null && device == previousDevice) storageChange(previous,reading) else null
                timing.snapshot(reading.elapsed, change != null)
                previousDevice = device
                previous = reading
            }
            probeView = state
            if (!state.running) main.removeCallbacks(probeTimeout)
        }
        probe = current
        main.postDelayed(probeTimeout,30000)
        current.start()
    }

    private val trialPrefs = context.getSharedPreferences("history-trial-08",0)
    private val archive = java.io.File(context.noBackupFilesDir,"history-08.bin")
    private var trial: Trial? = null
    private val syncPrefs = context.getSharedPreferences("history-sync-trial-09",0)
    private val syncArchive = java.io.File(context.noBackupFilesDir,"history-sync-09.bin")
    private var syncTrial: SyncTrial? = null
    private var syncChannels = emptyList<BluetoothGattCharacteristic>()
    private var syncEnabling = 0
    internal var syncUsed by mutableStateOf(syncPrefs.getBoolean("used",false))
        private set
    internal var syncActive by mutableStateOf(false)
        private set
    internal var syncReport by mutableStateOf(syncPrefs.getString("report",null))
        private set
    internal var syncHasArchive by mutableStateOf(syncArchive.exists())
        private set

    private var channels = emptyList<BluetoothGattCharacteristic>()
    private var enabling = 0
    internal var trialReport by mutableStateOf(trialPrefs.getString("report",null))
        private set
    internal var trialActive by mutableStateOf(false)
        private set
    internal var savingTrial by mutableStateOf(false)
        private set
    internal var hasArchive by mutableStateOf(archive.exists())
        private set
    internal var trialUsed by mutableStateOf(trialPrefs.getBoolean("used",false))
        private set

    internal suspend fun previewArchive() = previewFields()?.mapNotNull { it.cardiac }

    internal suspend fun previewFields() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            require(archive.length() in 1..65536)
            archiveFields(archive.readBytes(),Instant.now().epochSecond)
        }.getOrNull()
    }

    internal fun deleteArchive() {
        if (!savingTrial && archive.delete()) hasArchive = false
    }

    internal fun beginTrial(port: ProbeTransport) {
        if (debugLogging || port !== probePort || trialUsed || trialActive || savingTrial || info["Firmware"] != "50.44.1.0" ||
            probeView?.summary == null || probeView?.message?.contains("cleanup unconfirmed") != false) return
        val link = gatt ?: return
        val service = link.getService(whoop) ?: return
        channels = listOf(3,4,5,7).mapNotNull { number ->
            service.getCharacteristic(UUID.fromString("fd4b000$number-cce1-4033-93ce-002d5875f58a"))
                ?.takeIf { it.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0 &&
                    it.getDescriptor(sig("2902")) != null }
        }
        if (channels.size != 4) {
            trialReport = "Missing history notification channels. No request issued."
            return
        }
        enabling = 0
        trial = Trial(SystemClock.elapsedRealtime())
        trialActive = true
        trialReport = "Enabling notifications…"
        main.postDelayed({ if (trial != null) close("Time limit") },15000)
        advanceTrial(link)
    }

    private fun advanceTrial(link: BluetoothGatt) {
        val run = trial ?: return
        if (run.expired(SystemClock.elapsedRealtime())) return close("Time limit")
        if (enabling < channels.size) {
            val channel = channels[enabling]
            val descriptor = channel.getDescriptor(sig("2902"))
            val ok = runCatching {
                link.setCharacteristicNotification(channel,true) &&
                    if (Build.VERSION.SDK_INT >= 33)
                        link.writeDescriptor(descriptor,BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == BluetoothStatusCodes.SUCCESS
                    else {
                        descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        link.writeDescriptor(descriptor)
                    }
            }.getOrDefault(false)
            stats.notificationRequest(channel.uuid,true,ok)
            linkSummary = stats.summary()
            if (!ok) close("Notification setup failed")
            return
        }
        val tx = probePort?.request ?: return close("No command channel")
        // Consume permission before writing. Process death must never cause a repeat.
        trialUsed = true
        val reserved = runCatching { trialPrefs.edit().putBoolean("used",true)
            .putString("report","Trial interrupted. Do not repeat.").commit() }.getOrDefault(false)
        if (!reserved) return close("Cannot reserve trial")
        val packet = run.request(SystemClock.elapsedRealtime()) ?: return close("Time limit")
        trialReport = "Waiting for history…"
        val ok = runCatching {
            val mode = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            if (Build.VERSION.SDK_INT >= 33)
                link.writeCharacteristic(tx,packet,mode) == BluetoothStatusCodes.SUCCESS
            else {
                tx.writeType = mode
                tx.value = packet
                link.writeCharacteristic(tx)
            }
        }.getOrDefault(false)
        if (!ok) close("History write rejected")
    }

    internal fun beginSyncTrial(port: ProbeTransport) {
        if (debugLogging || port !== probePort || syncUsed || syncTrial != null || trial != null ||
            sizePending || info["Firmware"] != "50.44.1.0" ||
            probeView?.summary == null || probeView?.message?.contains("cleanup unconfirmed") != false) return
        val link = gatt ?: return
        val service = link.getService(whoop) ?: return
        val found = listOf(3,4,5,7).mapNotNull { number ->
            service.getCharacteristic(UUID.fromString("fd4b000$number-cce1-4033-93ce-002d5875f58a"))
                ?.takeIf { it.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0 &&
                    it.getDescriptor(sig("2902")) != null }
        }
        if (found.size != 4) {
            syncReport = "Required history channels unavailable. No command sent."
            return
        }
        // Reserve the fresh, separately approved test before ANY new proprietary write.
        val reserved = runCatching { syncPrefs.edit().putBoolean("used",true)
            .putString("report","SYNC-09 interrupted · do not repeat.").commit() }.getOrDefault(false)
        if (!reserved) { syncReport = "Could not reserve sync attempt. No command sent."; return }
        syncUsed = true
        syncChannels = found
        syncEnabling = 0
        val run = SyncTrial(SystemClock.elapsedRealtime(),responseId)
        syncTrial = run
        syncActive = true
        syncReport = "SYNC-09 · enabling notifications"
        main.postDelayed({ if (syncTrial === run) close("Sync test time limit") }, 30000)
        advanceSync(link)
    }

    private fun advanceSync(link: BluetoothGatt) {
        val run = syncTrial ?: return
        if (run.expired(SystemClock.elapsedRealtime())) return close("Sync test time limit")
        if (syncEnabling < syncChannels.size) {
            val channel = syncChannels[syncEnabling]
            val descriptor = channel.getDescriptor(sig("2902")) ?: return close("Missing subscription descriptor")
            val ok = runCatching {
                link.setCharacteristicNotification(channel,true) &&
                    if (Build.VERSION.SDK_INT >= 33)
                        link.writeDescriptor(descriptor,BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == BluetoothStatusCodes.SUCCESS
                    else {
                        descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        link.writeDescriptor(descriptor)
                    }
            }.getOrDefault(false)
            stats.notificationRequest(channel.uuid,true,ok)
            linkSummary = stats.summary()
            if (!ok) close("Sync subscription setup failed")
            return
        }
        val packet = run.syncRequest(SystemClock.elapsedRealtime()) ?: return close("Sync command unavailable")
        syncReport = "SYNC-09 · sending 96"
        if (!queueSyncWrite(link,packet)) close("Sync 96 write rejected")
    }

    private fun queueSyncWrite(link: BluetoothGatt, packet: ByteArray): Boolean {
        val tx = probePort?.request ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= 33)
                link.writeCharacteristic(tx,packet,BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) ==
                    BluetoothStatusCodes.SUCCESS
            else {
                tx.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                tx.value = packet
                link.writeCharacteristic(tx)
            }
        }.getOrDefault(false)
    }

    private fun advanceSyncHistory(link: BluetoothGatt, run: SyncTrial) {
        if (syncTrial !== run) return
        val packet = run.historyRequest(SystemClock.elapsedRealtime()) ?: return close("Sync sequence could not advance")
        syncReport = "SYNC-09 · sending 22, waiting for first record or END"
        if (!queueSyncWrite(link,packet)) close("History 22 write rejected")
    }

    private fun finishSyncTrial(run: SyncTrial, message: String) {
        syncTrial = null
        syncChannels = emptyList()
        syncActive = false
        run.finish(message)
        val summary = run.report()
        syncReport = summary
        Thread {
            val frames = run.archive()
            // Separate file; the original 0.8 sample and 7-day phone database stay untouched.
            val saved = runCatching {
                if (frames.isNotEmpty()) {
                    val tmp = java.io.File(syncArchive.parentFile,"history-sync-09.tmp")
                    tmp.outputStream().use { it.write(frames); it.fd.sync() }
                    if (!tmp.renameTo(syncArchive)) error("Atomic rename failed")
                }
            }.isSuccess
            val result = summary + if (!saved) "\nPrivate sample save failed" else ""
            syncPrefs.edit().putString("report",result).apply()
            Handler(Looper.getMainLooper()).post {
                syncReport = result
                syncHasArchive = syncArchive.exists()
            }
        }.start()
    }

    private fun finishTrial(run: Trial, message: String) {
        trial = null
        channels = emptyList()
        trialActive = false
        run.finish(message)
        trialReport = run.report()
        savingTrial = true
        Thread {
            val data = run.archive()
            val saved = runCatching {
                if (data.isNotEmpty()) archive.outputStream().use { it.write(data); it.fd.sync() }
            }.isSuccess
            if (!saved) archive.delete()
            val report = run.report() + if (!saved) "\nPrivate save failed" else ""
            trialPrefs.edit().putString("report", report).apply()
            Handler(Looper.getMainLooper()).post {
                trialReport = report
                hasArchive = archive.exists()
                savingTrial = false
            }
        }.start()
    }

    private fun allowProbe(g: BluetoothGatt) {
        probePort = ProbeTransport.from(g,g.getService(whoop)) { enable, queued ->
            stats.notificationRequest(responseId,enable,queued)
            linkSummary = stats.summary()
        }
    }

    private val timeout = Runnable { retry("Bluetooth request timed out") }
    private val stale = Runnable {
        latest.value = null
        status = "No recent heart rate"
    }

    private fun guarded(block: () -> Unit) {
        try { block() }
        catch (_: SecurityException) { close("Allow Nearby devices in Settings") }
        catch (_: IllegalStateException) { retry("Check Bluetooth") }
        catch (_: IllegalArgumentException) { close("Bluetooth operation rejected") }
    }

    fun stopScan() {
        val callback = scan ?: return
        scan = null
        scanning = false
        runCatching { scanner?.stopScan(callback) }
        status = "Scan stopped · ${devices.size} nearby"
    }

    private fun releaseLink() {
        stopScan()
        main.removeCallbacksAndMessages(null)
        probe?.disconnect()
        probe = null
        if (linkSummary.isNotBlank()) lastLink = stats.summary().replaceFirst("Current link","Previous link")
        stats = LinkStats()
        linkSummary = ""
        sizePending = false
        sizeAttempted = false
        probePort = null
        probeView = null
        change = null
        timing.released(SystemClock.elapsedRealtime())
        val old = gatt
        gatt = null
        runCatching { old?.disconnect() }
        runCatching { old?.close() }
        latest.value = null
        reads.clear()
        hr = null
        info.clear()
        services = emptyList()
        advertisedSensors = emptySet()
    }

    fun close(reason: String = "Disconnected") {
        bleDebug?.let { recorder ->
            bleDebug = null
            debugLogging = false
            debugSettingUp = false
            debugChannels = emptyList()
            debugStatus = "Finalizing passive BLE trace…"
            recorder.finish(reason) {
                debugReady = recorder.file.exists() && recorder.file.length() > 0L
                debugStatus = if (debugReady)
                    "Passive BLE trace ready · $debugNotifications notifications"
                    else "Could not finalize private BLE trace"
            }
        }
        releaseLink()
        trial?.let { finishTrial(it,reason) }
        syncTrial?.let { finishSyncTrial(it,reason) }
        target = null
        selected = null
        failures = 0
        retries = 0
        val done = stopped
        stopped = null
        sessionStats = Session()
        trace = emptyList()
        averages = emptyList()
        latest.value = null
        devices.clear()
        status = reason
        done?.invoke()
    }

    fun discover() = guarded {
        close("Enable Bluetooth to scan")
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        val le = adapter?.bluetoothLeScanner ?: return@guarded
        scanner = le
        val callback = object : ScanCallback() {
            override fun onScanResult(type: Int, result: ScanResult) {
                main.post {
                    if (scan !== this || !result.isConnectable) return@post
                    guarded {
                        val record = result.scanRecord
                        val name = (record?.deviceName ?: result.device.name ?: "Unnamed").take(48)
                        val hint = record?.serviceUuids?.any { it.uuid == whoop } == true ||
                            name.contains("whoop", true)
                        val old = devices[result.device]
                        devices[result.device] = Candidate(result.device,
                            if (name == "Unnamed") old?.name ?: name else name,
                            result.rssi, hint || old?.hint == true)
                    }
                }
            }
            override fun onScanFailed(code: Int) {
                main.post { if (scan === this) close("Scan failed ($code) · retry later") }
            }
        }
        scan = callback
        scanning = true
        status = "Scanning for 20 seconds"
        le.startScan(callback)
        main.postDelayed({ if (scan === callback) stopScan() }, 20000)
    }

    fun connect(candidate: Candidate, onStop: () -> Unit) {
        close("Connecting…")
        clearLastLink()
        stopped = onStop
        if (candidate.device != previousDevice) forgetRange()
        recovery.reset()
        target = candidate
        selected = candidate.name
        session = UUID.randomUUID().toString()
        attempt()
    }

    private fun attempt() = guarded {
        val device = target?.device ?: return@guarded
        if (context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled != true) {
            retry("Bluetooth off")
            return@guarded
        }
        status = if (retries > 0) "Reconnecting…" else "Connecting…"
        gatt = device.connectGatt(context, false, callbacks, BluetoothDevice.TRANSPORT_LE)
        if (gatt == null) retry("Connection unavailable") else arm()
    }

    // Keep the same session and never scan for a substitute device.
    private fun retry(reason: String) {
        if (trial != null || syncTrial != null || target == null) return close(reason)
        recovery.interrupted(SystemClock.elapsedRealtime())
        releaseLink()
        val seconds = retryDelay(failures++)
        retries++
        status = "$reason · retry in ${seconds}s"
        main.postDelayed({ attempt() }, seconds * 1000L)
    }

    private fun watchStream() {
        main.removeCallbacks(silence)
        main.postDelayed(silence, 45000)
    }

    private fun reported(key: String) = info[key]?.takeUnless { it.startsWith("Unavailable") }

    private fun arm() {
        main.removeCallbacks(timeout)
        main.postDelayed(timeout, 20000)
    }

    private fun dispatch(link: BluetoothGatt, block: () -> Unit) {
        main.post { if (link === gatt) guarded(block) }
    }

    private fun next(link: BluetoothGatt) {
        main.removeCallbacks(timeout)
        while (reads.isNotEmpty()) {
            if (link.readCharacteristic(reads.removeFirst())) {
                arm()
                return
            }
        }
        val c = hr
        val descriptor = c?.getDescriptor(sig("2902"))
        if (c == null || descriptor == null ||
            c.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY == 0) {
            allowProbe(link)
            status = "Standard HR notifications unavailable"
            return
        }
        status = "Subscribing to standard HR…"
        if (link.setCharacteristicNotification(c, true)) {
            val queued = if (Build.VERSION.SDK_INT >= 33) {
                link.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) ==
                    BluetoothStatusCodes.SUCCESS
            } else {
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                link.writeDescriptor(descriptor)
            }
            stats.notificationRequest(c.uuid,true,queued)
            linkSummary = stats.summary()
            if (queued) {
                arm()
                return
            }
        }
        retry("HR subscription rejected")
    }

    private val callbacks = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, code: Int, state: Int) =
            dispatch(g) {
                bleDebug?.log("CONNECTION_CALLBACK GATT_status=$code BLE_state=$state")
                if (code != 0 || state == BluetoothProfile.STATE_DISCONNECTED) {
                    retry("Disconnected · GATT $code")
                } else if (state == BluetoothProfile.STATE_CONNECTED) {
                    val at = SystemClock.elapsedRealtime()
                    timing.connected(at)
                    stats.connected(at)
                    status = "Discovering services…"
                    arm()
                    if (!g.discoverServices()) retry("Service discovery rejected")
                }
            }

        override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) = dispatch(g) {
            bleDebug?.log("MTU_CALLBACK mtu=$mtu GATT_status=$status")
            main.removeCallbacks(sizeTimeout)
            sizePending = false
            stats.negotiated(mtu,status)
            linkSummary = stats.summary()
        }

        override fun onServicesDiscovered(g: BluetoothGatt, code: Int) = dispatch(g) {
            if (code != 0) return@dispatch retry("Discovery failed · GATT $code")
            stats.security(linkSecurity(g.device))
            g.services.filter { it.uuid == whoop || it.uuid == sig("180d") }.forEach { service ->
                service.characteristics.forEach { c ->
                    stats.discovered(c.uuid,c.properties,c.getDescriptor(sig("2902")) != null)
                }
            }
            linkSummary = stats.summary()
            services = g.services.map { service ->
                val prefix = if (service.uuid == whoop) "WHOOP family candidate\n" else ""
                prefix + service.uuid + service.characteristics.joinToString("") {
                    "\n  ↳ ${it.uuid}"
                }
            }
            advertisedSensors = buildSet {
                if (g.getService(sig("1822")) != null) add("Pulse oximeter")
                if (g.getService(sig("1810")) != null) add("Blood pressure")
                if (g.getService(whoop) != null) add("WHOOP family")
            }
            hr = g.getService(sig("180d"))?.getCharacteristic(sig("2a37"))
            labels.keys.forEach { id ->
                val service = if (id == sig("2a19")) "180f" else "180a"
                g.getService(sig(service))?.getCharacteristic(id)?.let {
                    if (it.properties and BluetoothGattCharacteristic.PROPERTY_READ != 0) reads.add(it)
                }
            }
            status = "Reading device information…"
            next(g)
        }

        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, code: Int) {
            handleRead(g, c, code, c.value?.clone())
        }

        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic,
                                          value: ByteArray, status: Int) {
            handleRead(g, c, status, value)
        }

        private fun handleRead(g: BluetoothGatt, c: BluetoothGattCharacteristic,
                               code: Int, bytes: ByteArray?) {
            dispatch(g) {
                val label = labels[c.uuid] ?: return@dispatch
                stats.read(label,bytes?.size ?: 0,code,SystemClock.elapsedRealtime())
                linkSummary = stats.summary()
                info[label] = when {
                    code != 0 -> "Unavailable · $code"
                    bytes == null || bytes.isEmpty() -> "Unavailable"
                    label == "Battery" -> (bytes[0].toInt() and 255).let {
                        if (it <= 100) "$it%" else "Invalid"
                    }
                    else -> bytes.decodeToString().filterNot { it.isISOControl() }.take(64).ifBlank { "Unavailable" }
                }
                next(g)
            }
        }

        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, code: Int) =
            dispatch(g) {
                stats.callback(d.characteristic.uuid,true,code,SystemClock.elapsedRealtime())
                bleDebug?.log("CCCD_CALLBACK channel=${d.characteristic.uuid.toString().substring(4,8)} GATT_status=$code")
                if (trial == null) linkSummary = stats.summary()
                if (debugSettingUp) {
                    if (code != 0 || d.characteristic !== debugChannels.getOrNull(debugEnabling))
                        return@dispatch close("Passive trace: CCCD callback failed or out of order")
                    debugEnabling++
                    advancePassiveDebug(g)
                    return@dispatch
                }
                if (syncTrial != null) {
                    if (code != 0 || d.characteristic !== syncChannels.getOrNull(syncEnabling))
                        return@dispatch close("Sync notification setup error")
                    syncEnabling++
                    advanceSync(g)
                    return@dispatch
                }
                if (trial != null) {
                    if (code != 0 || d.characteristic !== channels.getOrNull(enabling))
                        return@dispatch close("Notification setup error")
                    enabling++
                    advanceTrial(g)
                    return@dispatch
                }
                if (d === probePort?.descriptor) {
                    probe?.subscribed(code)
                    return@dispatch
                }
                if (d.characteristic !== hr) return@dispatch
                main.removeCallbacks(timeout)
                if (code != 0) return@dispatch retry("HR subscription failed · $code")
                allowProbe(g)
                status = "Subscribed · waiting for HR"
                watchStream()
            }

        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, code: Int) =
            dispatch(g) {
                if (c !== probePort?.request) return@dispatch
                bleDebug?.log("GATT_WRITE_CALLBACK channel=0002 status=$code vendor_mode=NO_COMMANDS_QUEUED")
                stats.callback(c.uuid,false,code,SystemClock.elapsedRealtime())
                if (trial == null) linkSummary = stats.summary()
                val sync = syncTrial
                if (sync != null) {
                    if (sync.waitingForSyncWrite) {
                        if (!sync.syncWritten(code,SystemClock.elapsedRealtime()))
                            return@dispatch close("Sync write unsuccessful")
                        // Never send 22 on the GATT write callback alone.
                        // The matching WHOOP 96 response can arrive before or after this callback.
                        main.postDelayed({
                            if (syncTrial === sync && sync.canSendHistory(SystemClock.elapsedRealtime()))
                                advanceSyncHistory(g,sync)
                        },550)
                    } else if (sync.waitingForHistoryWrite) {
                        if (!sync.historyWritten(code,SystemClock.elapsedRealtime()))
                            return@dispatch close("History write unsuccessful")
                    }
                    return@dispatch
                }
                if (trial != null) {
                    if (code != 0) close("History write failed")
                } else probe?.written(code)
            }

        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            handleHeart(g, c, c.value?.clone() ?: return)
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, bytes: ByteArray) {
            handleHeart(g, c, bytes)
        }

        private fun handleHeart(g: BluetoothGatt, c: BluetoothGattCharacteristic, bytes: ByteArray) {
            val received = Instant.now()
            val elapsed = SystemClock.elapsedRealtime()
            dispatch(g) {
                if (c === hr || c.service?.uuid == whoop) stats.notification(c.uuid,bytes,elapsed)
                bleDebug?.let { debug ->
                    if (c === hr || c.service?.uuid == whoop) {
                        debug.received(c.uuid,bytes)
                        debugNotifications++
                    }
                }
                if (trial == null) linkSummary = stats.summary()
                val sync = syncTrial
                if (sync != null && syncChannels.any { it === c }) {
                    sync.receive(c.uuid,bytes,SystemClock.elapsedRealtime())
                    sync.reason?.let { close(it); return@dispatch }
                    // After the half-second gate, an asynchronously arriving WHOOP
                    // success response may authorize exactly one queued 22 request.
                    if (sync.canSendHistory(SystemClock.elapsedRealtime()))
                        advanceSyncHistory(g,sync)
                    return@dispatch
                }
                val run = trial
                if (run != null && channels.any { it === c }) {
                    run.receive(c.uuid,bytes,SystemClock.elapsedRealtime())
                    run.reason?.let { close(it) }
                    return@dispatch
                }
                if (c === probePort?.response) {
                    probe?.receive(bytes)
                    return@dispatch
                }
                if (c !== hr) return@dispatch
                watchStream()
                main.removeCallbacks(stale)
                latest.value = decode(bytes)?.let {
                    recovery.received(SystemClock.elapsedRealtime())
                    failures = 0
                    sessionStats.add(Point(received.epochSecond, it.bpm))
                    trace = sessionStats.trace()
                    averages = sessionStats.averages()
                    Observation(session, reported("Model"), reported("Firmware"), received, it).also(persist)
                }
                status = if (latest.value == null) "Rejected HR packet or lost contact" else "Live · standard HR"
                main.postDelayed(stale, 10000)
            }
        }
    }
}
