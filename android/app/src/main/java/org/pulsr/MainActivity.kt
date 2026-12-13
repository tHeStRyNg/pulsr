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
    private val radio by lazy { Radio(applicationContext) }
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
                    Epoch(radio) {
                        if (required.all { checkSelfPermission(it) == PERMISSION_GRANTED }) radio.discover()
                        else request.launch(required)
                    }
                }
            }
        }
    }

    override fun onStop() {
        radio.close("Session ended · scan again")
        super.onStop()
    }
}

@Composable
internal fun Diagnostics(radio: Radio, scan: () -> Unit) {
    val observation by radio.latest.collectAsStateWithLifecycle()
    val type = MaterialTheme.typography
    val selected = radio.selected
    val rows = radio.devices.values.sortedByDescending { it.hint }
    LazyColumn(Modifier.widthIn(max = 640.dp).padding(horizontal = 20.dp),
        contentPadding = PaddingValues(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Device", style = type.headlineLarge)
            Text(radio.status, style = type.titleMedium)
            observation?.let {
                Text("${it.reading.bpm} BPM · Received ${it.received}", style = type.bodySmall)
                Text("RR intervals · " + it.reading.rrMs.joinToString { ms ->
                    "%.1f ms".format(ms)
                }.ifEmpty { "Unavailable" })
            }
        }
        item {
            selected?.let { Text(it, style = type.headlineSmall) }
            Button(onClick = {
                when {
                    selected != null -> radio.close()
                    radio.scanning -> radio.stopScan()
                    else -> scan()
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text(when {
                    selected != null -> "Disconnect"
                    radio.scanning -> "Stop scan"
                    else -> "Scan nearby"
                })
            }
            Text(if (selected == null) "Select only your device. Names and signal strength are clues, not proof of identity."
                else "Open Home for the live chart. Leaving the app ends this session.")
        }
        items(rows, key = { it.device.address }) { row ->
            OutlinedCard(onClick = { radio.connect(row) }, modifier = Modifier.fillMaxWidth()) {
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
                Text("GATT services (${radio.services.size})", style = type.titleLarge)
            }
            items(radio.services) {
                Text(it, style = type.bodySmall, fontFamily = FontFamily.Monospace)
            }
        }
        item { Text("Session only  ·  No uploads  ·  Wellness use", style = type.labelMedium) }
    }
}
