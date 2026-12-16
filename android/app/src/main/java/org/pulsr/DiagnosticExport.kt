package org.pulsr

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun DiagnosticExport(radio: Radio, history: History) {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var report by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var notice by rememberSaveable { mutableStateOf("") }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val snapshot = report
        if (uri == null || snapshot == null) {
            notice = "Save cancelled"
        } else scope.launch {
            busy = true
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    checkNotNull(resolver.openOutputStream(uri, "wt")).bufferedWriter().use { it.write(snapshot) }
                }.isSuccess
            }
            busy = false
            notice = if (ok) "Report saved" else "Could not save. Choose another folder."
            if (ok) report = null
        }
    }
    Card(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Caption("Diagnostic report")
            Text("Includes current and previous channel summaries, 24-hour phone coverage and any trial counts. Run analysis above to include strap metadata. No personal readings or device IDs.")
            OutlinedButton(enabled = !busy && radio.probeView?.running != true, onClick = {
                notice = ""
                busy = true
                scope.launch {
                    val end = Instant.now()
                    val snapshot = diagnosticReportBuilder(radio)
                    val coverage = history.summary(end.minusSeconds(86400), end)
                    val candidates = if (radio.hasArchive) radio.previewArchive() else null
                    val audit = if (!candidates.isNullOrEmpty()) history.compare(candidates) else null
                    report = snapshot(coverage) + audit?.let {
                        "\nUnverified comparison with phone receipts" +
                            "\nSame second and BPM = ${it.matched}" +
                            "\nDifferent BPM = ${it.conflicts}" +
                            "\nNo phone reading = ${it.uncovered.size}"
                    }.orEmpty()
                    busy = false
                }
            }) { Text("Preview report") }
            if (notice.isNotEmpty()) Text(notice)
        }
    }
    report?.let { snapshot ->
        AlertDialog(onDismissRequest = { if (!busy) report = null },
            title = { Text("Review before saving") },
            text = { Text(snapshot, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    runCatching { save.launch("EPOCH-HEALTH-0.9.2.txt") }
                        .onFailure { notice = "File picker unavailable"; report = null }
                }) { Text("Save report") }
            },
            dismissButton = { TextButton(enabled = !busy, onClick = { report = null }) { Text("Cancel") } })
    }
}

private fun diagnosticReportBuilder(radio: Radio): (Coverage?) -> String {
    val firmware = radio.info["Firmware"]
    val retries = radio.retries
    val count = radio.recovery.count
    val longest = radio.recovery.longestMs
    val result = radio.probeView
    val change = radio.change
    val age = radio.timing.age(android.os.SystemClock.elapsedRealtime())
    val gap = radio.timing.priorGapMs
    val link = listOf(radio.linkSummary,radio.lastLink).filter { it.isNotBlank() }.joinToString("") { "\n$it" }
    val trial = radio.trialReport?.let { "\nOriginal 0.8 trial (retained)\n$it" }.orEmpty()
    val sync = radio.syncReport?.let { "\nSYNC-09 independent trial\n$it" }.orEmpty()
    return { diagnosticReport(firmware, retries, count, longest, result, change, it, age, gap) + link + trial + sync }
}
