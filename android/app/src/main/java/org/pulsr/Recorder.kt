package org.pulsr

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.compose.runtime.*

class EpochApp : Application() {
    val history by lazy { History(this) }
    override fun onCreate() {
        super.onCreate()
        history.maintain()
    }
    val reminders by lazy { Reminders(this) }
    val radio by lazy {
        Radio(this) { observation ->
            history.record(observation)
            reminders.check(observation)
        }
    }
    var pending by mutableStateOf<Candidate?>(null)
        private set

    fun start(device: Candidate) {
        if (pending != null || radio.selected != null) return
        radio.stopScan()
        pending = device
        try {
            startForegroundService(Intent(this, Recorder::class.java))
        } catch (_: RuntimeException) {
            finish("Unable to start recorder. Check Nearby devices and try again.")
        }
    }

    fun acquire(stop: () -> Unit) {
        val choice = pending ?: return
        pending = null
        radio.connect(choice) { reminders.configure(null); stop() }
    }

    fun finish(reason: String = "Recording stopped") {
        pending = null
        radio.close(reason)
        stopService(Intent(this, Recorder::class.java))
    }
}

class Recorder : Service() {
    private val app get() = application as EpochApp
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            app.finish()
            return START_NOT_STICKY
        }
        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Wearable recording",
                NotificationManager.IMPORTANCE_LOW))
            val open = PendingIntent.getActivity(this, 1, Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
            val stop = PendingIntent.getService(this, 2, Intent(this, Recorder::class.java)
                .setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
            val notice = Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.recorder)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentTitle("EPOCH Health • Recorder active")
                .setContentText("Listening for your wearable. Tap for signal status.")
                .setOnlyAlertOnce(true).setOngoing(true).setContentIntent(open)
                .addAction(Notification.Action.Builder(null, "Stop", stop).build()).build()
            startForeground(17, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
            app.acquire { stopSelf() }
            if (app.radio.selected == null) stopSelf()
        } catch (_: RuntimeException) {
            app.finish("Recorder unavailable. Check Bluetooth permissions.")
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (app.radio.selected != null) app.radio.close("Recorder stopped")
        super.onDestroy()
    }

    private companion object {
        const val STOP = "org.epochhealth.STOP"
        const val CHANNEL = "wearable"
    }
}
