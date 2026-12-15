package org.pulsr

import java.time.LocalDate

internal const val BASE_SLEEP_MINUTES = 465

internal data class DebtDay(val day: LocalDate, val change: Int?, val balance: Int?)
internal data class SleepDebt(val days: List<DebtDay>) {
    val observed = days.count { it.change != null }
    val balance = days.asReversed().firstNotNullOfOrNull { it.balance }
    val shortfall = days.sumOf { (it.change ?: 0).coerceAtLeast(0) }
    val repaid = days.sumOf { -(it.change ?: 0).coerceAtMost(0) }
}

// Calendar window by local wake date. Never charge an earlier shortfall twice.
internal fun sleepDebt(today: LocalDate, nights: Map<LocalDate,Night>): SleepDebt {
    var balance = 0
    return SleepDebt((6L downTo 0L).map { offset ->
        val date = today.minusDays(offset)
        val slept = nights[date]?.asleepMinutes ?: return@map DebtDay(date,null,null)
        val change = (BASE_SLEEP_MINUTES - slept).coerceAtLeast(-balance)
        balance += change
        DebtDay(date,change,balance)
    })
}
