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
class Radio(private val context: Context) : BiometricDataSource {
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
    private val timeout = Runnable { close("Bluetooth request timed out") }
    private val stale = Runnable {
        latest.value = null
        status = "No recent heart rate"
    }

    private fun guarded(block: () -> Unit) {
        try { block() }
        catch (_: SecurityException) { close("Allow Nearby devices in Settings") }
        catch (_: IllegalStateException) { close("Check Bluetooth and retry") }
        catch (_: IllegalArgumentException) { close("Bluetooth operation rejected") }
    }

    fun stopScan() {
        val callback = scan ?: return
        scan = null
        scanning = false
        runCatching { scanner?.stopScan(callback) }
        status = "Scan stopped · ${devices.size} nearby"
    }

    fun close(reason: String = "Disconnected") {
        stopScan()
        main.removeCallbacksAndMessages(null)
        val old = gatt
        gatt = null
        runCatching { old?.disconnect() }
        runCatching { old?.close() }
        selected = null
        reads.clear()
        hr = null
        info.clear()
        services = emptyList()
        sessionStats = Session()
        trace = emptyList()
        averages = emptyList()
        latest.value = null
        devices.clear()
        status = reason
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

    fun connect(candidate: Candidate) = guarded {
        close("Connecting…")
        selected = candidate.name
        session = UUID.randomUUID().toString()
        gatt = candidate.device.connectGatt(context, false, callbacks, BluetoothDevice.TRANSPORT_LE)
        if (gatt == null) close("Connection unavailable") else arm()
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
            if (queued) {
                arm()
                return
            }
        }
        status = "HR subscription rejected"
    }

    private val callbacks = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, code: Int, state: Int) =
            dispatch(g) {
                if (code != 0 || state == BluetoothProfile.STATE_DISCONNECTED) {
                    close("Disconnected · GATT $code")
                } else if (state == BluetoothProfile.STATE_CONNECTED) {
                    status = "Discovering services…"
                    arm()
                    if (!g.discoverServices()) close("Service discovery rejected")
                }
            }

        override fun onServicesDiscovered(g: BluetoothGatt, code: Int) = dispatch(g) {
            if (code != 0) return@dispatch close("Discovery failed · GATT $code")
            services = g.services.map { service ->
                val prefix = if (service.uuid == whoop) "WHOOP family candidate\n" else ""
                prefix + service.uuid + service.characteristics.joinToString("") {
                    "\n  ↳ ${it.uuid}"
                }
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
                main.removeCallbacks(timeout)
                status = if (code == 0) "Subscribed · waiting for HR" else "HR subscription failed · $code"
            }

        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            handleHeart(g, c, c.value?.clone() ?: return)
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, bytes: ByteArray) {
            handleHeart(g, c, bytes)
        }

        private fun handleHeart(g: BluetoothGatt, c: BluetoothGattCharacteristic, bytes: ByteArray) {
            val received = Instant.now()
            dispatch(g) {
                if (c !== hr) return@dispatch
                main.removeCallbacks(stale)
                latest.value = decode(bytes)?.let {
                    sessionStats.add(Point(received.epochSecond, it.bpm))
                    trace = sessionStats.trace()
                    averages = sessionStats.averages()
                    Observation(session, reported("Model"), reported("Firmware"), received, it)
                }
                status = if (latest.value == null) "Rejected HR packet or lost contact" else "Live · standard HR"
                main.postDelayed(stale, 10000)
            }
        }
    }
}
