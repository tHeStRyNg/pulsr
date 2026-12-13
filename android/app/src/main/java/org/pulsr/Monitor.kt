package org.pulsr

import android.Manifest
import android.app.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.LocalDate

// A personal limit reminder, deliberately separate from rhythm analysis.
class Limit {
    private var first: Long? = null
    private var last: Long? = null
    private var notified: Long? = null
    fun reached(second: Long, bpm: Int, limit: Int): Boolean {
        if (last?.let { second - it !in 0L..5L } == true || bpm < limit) first = null
        last = second
        if (bpm < limit) return false
        if (first == null) first = second
        if (second - first!! < 30 || notified?.let { second - it < 900 } == true) return false
        notified = second
        first = second
        return true
    }
}

class Reminders(private val context: Context) {
    var threshold by mutableStateOf<Int?>(null)
        private set
    private var limit = Limit()
    private val manager get() = context.getSystemService(NotificationManager::class.java)
    fun configure(value: Int?) {
        limit = Limit()
        threshold = value
        if (value == null) manager.cancel(21)
    }
    fun allowed() = manager.areNotificationsEnabled() &&
        (manager.getNotificationChannel("limits")?.importance != NotificationManager.IMPORTANCE_NONE) &&
        (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED)

    fun check(o: Observation) {
        val target = threshold ?: return
        if (!limit.reached(o.received.epochSecond,o.reading.bpm,target)) return
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return
        try {
            manager.createNotificationChannel(NotificationChannel("limits","Personal reminders",
                NotificationManager.IMPORTANCE_DEFAULT))
            manager.notify(21,Notification.Builder(context,"limits")
                .setSmallIcon(R.drawable.recorder)
                .setVisibility(Notification.VISIBILITY_SECRET)
                .setContentTitle("EPOCH Health")
                .setContentText("Your personal activity limit was reached. Review in Health.")
                .setAutoCancel(true).build())
        } catch (_: SecurityException) { threshold = null }
    }
}

@Composable
internal fun Monitor(app: EpochApp, radio: Radio, rest: Int?, max: Int?, active: Boolean) {
    var since by remember(radio.selected) { mutableStateOf<Long?>(null) }
    val level = if (active && since != null)
        stressLevel(radio.trace.filter { it.second >= since!! },rest,max) else null
    Panel {
        Caption("Stress monitor   /   Live estimate")
        Line("Pulsr · 0–3", level?.let { "%.2f".format(it) } ?: "—")
        level?.let {
            LinearProgressIndicator(progress = { it.toFloat()/3 },modifier = Modifier.fillMaxWidth())
        }
        Text("Heart-rate proxy while awake and at rest. Uses up to five minutes since starting. Pause before activity or sleep.")
        if (rest == null || max == null || max !in 80..240 || max <= rest)
            Text("Save resting HR in Journal and set maximum HR under Session strain.")
        Button(enabled = since != null || (active && rest != null && max != null && max in 80..240 && max > rest),
            onClick = { since = if (since == null) java.time.Instant.now().epochSecond else null }) {
            Text(if (since == null) "Start resting check" else "End check")
        }
    }
    var text by remember { mutableStateOf("") }
    val reminders = app.reminders
    Panel {
        Caption("Personal heart-rate reminder")
        Text("One notification after 30 seconds at or above your limit. At most once every 15 minutes. No medical or rhythm alerts.")
        if (reminders.threshold != null) {
            Line("This recording", "${reminders.threshold} bpm")
            TextButton(onClick = { reminders.configure(null) }) { Text("Turn off") }
        } else if (radio.selected == null) Text("Start recording to enable reminders.")
        else if (!reminders.allowed()) Text("Allow notifications in Android settings first.")
        else {
            NumberField("Your upper limit · bpm",text) { text = it }
            Button(enabled = text.toIntOrNull() in 20..250, onClick = {
                reminders.configure(text.toIntOrNull())
            }) { Text("Enable for this recording") }
        }
    }
}

@Composable
internal fun CyclePanel(today: LocalDate) {
    val prefs = LocalContext.current.getSharedPreferences("cycle-v1",0)
    var expanded by remember { mutableStateOf(false) }
    var day by remember(today) { mutableStateOf(today) }
    var dates by remember { mutableStateOf(prefs.all.keys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()) }
    Panel {
        Caption("Cycle insights   /   Optional")
        TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Hide cycle history" else "Open private cycle log") }
        if (expanded) {
            Text("Save period start dates on this phone. Intervals reflect your entries only. No hormone measurements, pregnancy or fertility predictions.")
            val intervals = cycleLengths(dates)
            Line("Most recent start",dates.maxOrNull()?.toString() ?: "—")
            Line("Last interval",intervals.lastOrNull()?.let { "$it days" } ?: "—")
            if (intervals.size >= 2) Line("Mean interval","%.1f days".format(intervals.average()))
            Row {
                TextButton(onClick = { day = day.minusDays(1) }) { Text("‹ Prev") }
                TextButton(onClick = { day = today }) { Text(day.toString()) }
                TextButton(enabled = day < today,onClick = { day = day.plusDays(1) }) { Text("Next ›") }
            }
            Button(onClick = {
                if (day in dates) {
                    prefs.edit().remove(day.toString()).apply()
                    dates = dates - day
                } else {
                    prefs.edit().putBoolean(day.toString(),true).apply()
                    dates = dates + day
                }
            }) { Text(if (day in dates) "Remove this date" else "Save period start") }
            dates.sortedDescending().forEach { date ->
                TextButton(onClick = { day = date }) { Text(date.toString()) }
            }
        }
    }
}
