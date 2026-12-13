package org.pulsr

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Manual entries are separate from phone capture history.
class Journal(context: Context) {
    private val prefs = context.getSharedPreferences("night-v1", Context.MODE_PRIVATE)
    val entries = mutableStateMapOf<LocalDate, Night>()

    suspend fun read() {
        val rows = withContext(Dispatchers.IO) {
            prefs.all.mapNotNull { (date, raw) ->
                runCatching {
                    val values = (raw as String).split(",").map { it.toIntOrNull() }
                    LocalDate.parse(date) to Night(values[0], values[1], values[2],
                        values.getOrNull(3), values.getOrNull(4), values.getOrNull(5),
                        journalExtras.mapIndexedNotNull { index, metric ->
                            values.getOrNull(6+index)?.let { metric to it }
                        }.toMap())
                }.getOrNull()
            }
        }
        entries.putAll(rows)
    }

    suspend fun save(day: LocalDate, night: Night?): Boolean {
        val ok = withContext(Dispatchers.IO) {
            val edit = prefs.edit()
            if (night == null) edit.remove(day.toString())
            else edit.putString(day.toString(), (listOf(night.asleepMinutes, night.sdnn, night.resting,
                night.oxygen, night.systolic, night.diastolic) + journalExtras.map { night.extra[it] })
                .joinToString(",") { it?.toString().orEmpty() })
            edit.commit()
        }
        if (ok) {
            if (night == null) entries.remove(day) else entries[day] = night
        }
        return ok
    }
}
