package org.pulsr

import android.Manifest.permission.*
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    private var allowScreenshots by mutableStateOf(false)

    private fun setCapture(enabled: Boolean) {
        if (enabled && !lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) return
        if (enabled) window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        allowScreenshots = enabled
    }

    override fun onPause() {
        setCapture(false)
        super.onPause()
    }

    private val radio get() = (application as EpochApp).radio
    private val required = arrayOf(BLUETOOTH_SCAN, BLUETOOTH_CONNECT)
    private val request = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (required.all { permission -> it[permission] == true }) radio.discover()
        else radio.close("Allow Nearby devices in Settings to scan")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            val colors = if (isSystemInDarkTheme()) darkColorScheme(
                primary = Color(0xFF67E7CC), onPrimary = Color(0xFF032922),
                background = Color(0xFF0B1015), surface = Color(0xFF0B1015),
                surfaceContainer = Color(0xFF19222B), secondaryContainer = Color(0xFF17413F),
                onSecondaryContainer = Color(0xFF80F3DD))
                else lightColorScheme(primary = Color(0xFF006858),
                background = Color(0xFFF1F5F8), surfaceContainer = Color.White,
                secondaryContainer = Color(0xFFBEF5E9), onSecondaryContainer = Color(0xFF004F44))
            MaterialTheme(colorScheme = colors) {
                Surface(Modifier.fillMaxSize()) {
                    Epoch(radio, allowScreenshots, ::setCapture) {
                        if (required.all { checkSelfPermission(it) == PERMISSION_GRANTED }) radio.discover()
                        else request.launch(if (android.os.Build.VERSION.SDK_INT >= 33)
                            required + POST_NOTIFICATIONS else required)
                    }
                }
            }
        }
    }

    override fun onStop() {
        radio.stopScan()
        super.onStop()
    }
}

@Composable
internal fun Diagnostics(radio: Radio, scan: () -> Unit, capture: Boolean, setCapture: (Boolean) -> Unit) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as EpochApp
    val observation by radio.latest.collectAsStateWithLifecycle()
    val type = MaterialTheme.typography
    val selected = radio.selected
    val rows = radio.devices.values.sortedByDescending { it.hint }
    LazyColumn(Modifier.widthIn(max = 640.dp).padding(horizontal = 20.dp),
        contentPadding = PaddingValues(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Device · ${BuildConfig.VERSION_NAME}", style = type.headlineLarge)
            Text(radio.status, style = type.titleMedium)
            observation?.let {
                Text("${it.reading.bpm} BPM · Received ${it.received}", style = type.bodySmall)
                Text("RR intervals · " + it.reading.rrMs.joinToString { ms ->
                    "%.1f ms".format(ms)
                }.ifEmpty { "Unavailable" })
            }
        }
        item {
            Panel {
                Caption("Privacy")
                Row(Modifier.fillMaxWidth().toggleable(value = capture, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = setCapture),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text("Allow screenshots", Modifier.weight(1f))
                    Switch(checked = capture, onCheckedChange = null)
                }
                Text("Also allows screen recording and casting. Turns off when you leave the app. Screenshots may sync with your photo library.", style = type.bodySmall)
            }
        }
        item {
            selected?.let { Text(it, style = type.headlineSmall) }
            Button(onClick = {
                when {
                    selected != null || app.pending != null -> app.finish()
                    radio.scanning -> radio.stopScan()
                    else -> scan()
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(when {
                    selected != null || app.pending != null -> "Stop recording"
                    radio.scanning -> "Stop scan"
                    else -> "Scan nearby"
                })
            }
            Text(if (selected == null) "Select your own strap to start background recording. Heart rate and optional RR are saved on this phone with a rolling 7-day history. Stop here or from the notification."
                else "You can switch apps or lock the phone. Keep Bluetooth on and the strap nearby.")
        }
        item {
            if (selected != null && !radio.trialActive && !radio.syncActive) {
                if (radio.sizePending) Text("Waiting for Android link size…") else StorageCard(radio)
                if (radio.linkSummary.isNotBlank()) Panel {
                    Caption("BLE channel monitor")
                    Text("Passive · This view sends no commands. Listed roles are expected uses, not evidence of a stream.",style=type.bodySmall)
                    Text(radio.linkSummary,style=type.bodySmall)
                    OutlinedButton(onClick=radio::refreshSecurity) { Text("Refresh Android link status") }
                    Text("A saved bond does not confirm encryption. Unknown means Android did not report it.",style=type.bodySmall)
                    val currentPort = radio.probePort
                    if (currentPort != null && !radio.sizeAttempted && radio.probeView == null) {
                        Text("Optional. Ask Android for a 247-byte MTU on this connection before Run analysis. No history request. A timeout ends recording.",style=type.bodySmall)
                        OutlinedButton(onClick = { radio.checkSize(currentPort) }) { Text("Check link size") }
                    }
                }
            }
            if (radio.lastLink.isNotBlank() && !radio.trialActive && !radio.syncActive) Panel {
                Caption("Previous BLE connection")
                Text(radio.lastLink,style=type.bodySmall)
                TextButton(onClick=radio::clearLastLink) { Text("Clear previous summary") }
            }
            val port = radio.probePort
            val result = radio.probeView
            if (radio.trialActive || radio.trialReport != null || result?.summary != null) Panel {
                Caption("Bracelet history  /  Experimental")
                radio.trialReport?.let { Text(it) }
                if (radio.trialActive) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Button(onClick = { app.finish() }) { Text("Stop trial and disconnect") }
                } else if (!radio.trialUsed && result?.summary != null && port != null) {
                    var confirm by remember(port) { mutableStateOf(false) }
                    if (radio.info["Firmware"] != "50.44.1.0" || result.message.contains("cleanup unconfirmed"))
                        Text("Requires firmware 50.44.1.0 and a clean range check.")
                    else Button(onClick = { confirm = true }) { Text("Try one history chunk") }
                    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
                        title = { Text("Request history once?") },
                        text = { Text("Only use your own WHOOP 5. This can move the read cursor and affect other apps. EPOCH will stop recording and disconnect after one chunk, 64 KiB or 15 seconds. No acknowledgement or deletion command. Records stay private on this phone. Device behavior is unverified.") },
                        confirmButton = { TextButton(onClick = { confirm = false; radio.beginTrial(port) }) {
                            Text("Request once") } },
                        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
                }
                if (radio.hasArchive) {
                    ArchiveView(radio,app.history)
                    var remove by remember { mutableStateOf(false) }
                    if (!remove) TextButton(onClick = { remove = true }) { Text("Remove private sample") }
                    else Row {
                        TextButton(onClick = { radio.deleteArchive(); remove = false }) { Text("Delete from phone") }
                        TextButton(onClick = { remove = false }) { Text("Cancel") }
                    }
                }
            }
            if (radio.syncActive || radio.syncReport != null || (port != null && result?.summary != null)) Panel {
                Caption("WHOOP 5 historical sync · SYNC-09")
                radio.syncReport?.let { Text(it) }
                if (radio.syncActive) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Temporary sync mode may persist until disconnection. No history acknowledgement is sent.")
                    Button(onClick = { app.finish() }) { Text("Stop test and disconnect") }
                } else if (radio.syncUsed) {
                    Text("One-time test consumed. No automatic repeat.")
                    if (radio.syncHasArchive) Text("Private historical frames saved on this phone; not imported into scores.")
                } else if (port != null && result?.summary != null) {
                    var confirmSync by remember(port) { mutableStateOf(false) }
                    if (radio.info["Firmware"] != "50.44.1.0" || result.message.contains("cleanup unconfirmed"))
                        Text("Requires firmware 50.44.1.0 and a clean range check.")
                    else OutlinedButton(onClick = { confirmSync = true }) { Text("One-time sync-mode history test") }
                    if (confirmSync) AlertDialog(onDismissRequest = { confirmSync = false },
                        title = { Text("Use one authorized history test?") },
                        text = { Text("On your own WHOOP 5.0 only. This sends ENTER_HIGH_FREQ_SYNC (96), then SEND_HISTORICAL_DATA (22) once after subscription callbacks. No ACK, trim, clock, reset, firmware or automatic retry. EPOCH disconnects at the first history chunk end, 64 KiB phone intake or 30 seconds. Sync mode might affect WHOOP until disconnect and cannot guarantee cursor safety. All data remain private. This separate permission is permanently consumed before command 96.") },
                        confirmButton = { TextButton(onClick = { confirmSync = false; radio.beginSyncTrial(port) }) {
                            Text("Run test once") } },
                        dismissButton = { TextButton(onClick = { confirmSync = false }) { Text("Cancel") } })
                }
            }
            if (selected == null && (radio.trialReport != null || radio.syncReport != null || radio.lastLink.isNotBlank()))
                DiagnosticExport(radio,app.history)
        }
        items(rows, key = { it.device.address }) { row ->
            OutlinedCard(onClick = { app.start(row) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(row.name, style = type.titleMedium)
                    Text("…${row.device.address.takeLast(5)}  ·  ${row.rssi} dBm" +
                        if (row.hint) "  ·  Possible WHOOP" else "")
                }
            }
        }
        if (selected != null) {
            item {
                Text("Device reports", style = type.titleLarge)
                listOf("Manufacturer", "Model", "Firmware", "Battery").forEach {
                    Text("$it  ·  ${radio.info[it] ?: "—"}")
                }
                if (!radio.trialActive && !radio.syncActive) DiagnosticExport(radio, app.history)
                Text("Service hints · no sensor values inferred", style = type.titleMedium)
                Text(radio.advertisedSensors.joinToString().ifEmpty { "No additional hints" })
                Text("Reconnect attempts · ${radio.retries}")
                Text("GATT services (${radio.services.size})", style = type.titleLarge)
            }
            items(radio.services) {
                Text(it, style = type.bodySmall, fontFamily = FontFamily.Monospace)
            }
        }
        if (selected != null || radio.debugLogging || radio.debugReady) {
            item { PassiveBleTracePanel(radio) }
        }
        item { Text("Local recording  ·  No uploads  ·  Wellness use", style = type.labelMedium) }
    }
}

@Composable
private fun StorageCard(radio: Radio) {
    val port = radio.probePort
    val result = radio.probeView
    var confirm by remember(port) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Caption("Strap storage   /   Experimental")
            when {
                port == null -> Text("Waiting for compatible WHOOP command channels. Standard BPM alone cannot show storage.")
                result == null -> {
                    Text("Query an estimated record count and ring positions. This does not download heart rate or sleep history. A successful check enables the separately approved SYNC-09 test below, once on supported firmware.")
                    OutlinedButton(onClick = { confirm = true }) { Text("Run analysis") }
                }
                else -> {
                    Text(result.message)
                    if (result.running) LinearProgressIndicator(Modifier.fillMaxWidth())
                    result.summary?.let {
                        Line("Estimated records",it.estimatedRecords.toString())
                        Line("Capacity · page slots",it.capacityPages.toString())
                        Line("Read position",it.readPage.toString())
                        Line("Write position",it.writePage.toString())
                        Line("Trim boundary",it.trimPage.toString())
                        Line("Wrap field",it.wraps.toString())
                        radio.change?.let { diff ->
                            HorizontalDivider()
                            Text("Since last check · ${diff.seconds}s", style = MaterialTheme.typography.titleSmall)
                            radio.timing.priorGapMs?.let { gap ->
                                Line("Time without app link", "${gap / 1000}s")
                            }
                            Line("Estimate change", "%+d".format(diff.recordDelta))
                            Line("Write position", if (diff.positionChanged) "Changed" else "Unchanged")
                            Line("Trim boundary", if (diff.trimChanged) "Changed" else "Unchanged")
                            Text("Elapsed time includes connected time. Movement alone does not prove biometric coverage.")
                        } ?: Text("For comparison, stop recording, keep wearing your strap, then reconnect and check again in this app session.")
                        TextButton(onClick = { radio.forgetRange() }) { Text("Forget comparison baseline") }
                        Text("Reported page fields, not physical addresses or hours. Zero does not prove the strap is empty.")
                    }
                    if (!result.running) Text("This is a range snapshot. The separate history trial appears below if eligible. A fresh range needs a new connection.")
                }
            }
        }
    }
    if (confirm && port != null) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Query this strap once?") },
        text = { Text("Only proceed on your own WHOOP 5.0. This retains the last successful range in memory for comparison, temporarily enables command responses and sends two experimental Bluetooth writes for hello and storage range. Firmware behavior is unverified. Cancel unexpected pairing prompts. No record transfer, trim, clock or firmware commands.") },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        confirmButton = { Button(onClick = { confirm = false; radio.checkStorage(port) }) { Text("Query range") } })
}
