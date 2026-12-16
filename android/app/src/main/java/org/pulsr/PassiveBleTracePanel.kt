package org.pulsr

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
internal fun PassiveBleTracePanel(radio: Radio) {
    var confirm by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Caption("WHOOP protocol decoder · passive DEBUG")
            Text("Detailed timestamped BLE transport log: channel, frame type, sequence, command, " +
                "event code, length, CRC16/CRC32, dropped/malformed frames and GATT callbacks.")
            Text("Raw biometric bytes, MAC addresses, serials and tokens are excluded. " +
                "WHOOP response fields are logged as hexadecimal; unknown meanings are not guessed.",
                style = MaterialTheme.typography.bodySmall)
            Text(radio.debugStatus,style = MaterialTheme.typography.bodySmall)
            if (radio.debugLogging) {
                Text("Received notifications · ${radio.debugNotifications}")
                Button(onClick = radio::stopPassiveDebug,modifier = Modifier.fillMaxWidth()) {
                    Text("Stop trace and disconnect")
                }
            } else if (radio.selected != null) {
                OutlinedButton(onClick = { confirm = true },modifier = Modifier.fillMaxWidth()) {
                    Text("Start passive BLE capture")
                }
            }
            if (!radio.debugLogging && radio.debugReady) {
                Button(enabled = !saving,onClick = {
                    saving = true
                    message = ""
                    scope.launch {
                        message = runCatching { radio.saveDebugToDownloads() }
                            .fold(
                                onSuccess = { "Saved to Downloads/$it" },
                                onFailure = { "Save failed: ${it.message ?: "unknown error"}" }
                            )
                        saving = false
                    }
                },modifier = Modifier.fillMaxWidth()) {
                    Text(if (saving) "Saving…" else "Save debug log to Downloads")
                }
            }
            if (message.isNotBlank()) Text(message,style = MaterialTheme.typography.bodySmall)
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Start passive WHOOP BLE trace?") },
        text = { Text("EPOCH will enable notification CCCDs on channels 0003, 0004, 0005 " +
            "and 0007. Those are Bluetooth subscription writes, not WHOOP vendor commands. " +
            "No history requests, sync commands, acknowledgements, trim or reset commands are sent. " +
            "Capture stops manually or after 10 minutes, then disconnects. " +
            "Only redacted decoded metadata is logged locally; export to Downloads is separate.") },
        confirmButton = { TextButton(onClick = {
            confirm = false
            radio.startPassiveDebug()
        }) { Text("Start capture") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
    )
}
