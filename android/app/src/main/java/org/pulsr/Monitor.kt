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
