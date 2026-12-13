package org.pulsr

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Only explicit daily entries are stored. No device IDs or BLE trace on disk.
class Journal(context: Context) {
    private val prefs = context.getSharedPreferences("night-v1", Context.MODE_PRIVATE)
    val entries = mutableStateMapOf<LocalDate, Night>()

    suspend fun read() {
        val rows = withContext(Dispatchers.IO) {
            prefs.all.mapNotNull { (date, raw) ->
                runCatching {
                    val values = (raw as String).split(",").map { it.toIntOrNull() }
                    LocalDate.parse(date) to Night(values[0], values[1], values[2])
                }.getOrNull()
            }
        }
        entries.putAll(rows)
    }

    suspend fun save(day: LocalDate, night: Night?): Boolean {
        val ok = withContext(Dispatchers.IO) {
            val edit = prefs.edit()
            if (night == null) edit.remove(day.toString())
            else edit.putString(day.toString(), listOf(night.asleepMinutes, night.sdnn, night.resting)
                .joinToString(",") { it?.toString().orEmpty() })
            edit.commit()
        }
        if (ok) {
            if (night == null) entries.remove(day) else entries[day] = night
        }
        return ok
    }
}
