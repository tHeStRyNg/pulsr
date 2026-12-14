package org.pulsr

// Offline only. One verified device and one clock epoch per comparison.
// No minute buckets are modified, even when timestamps and pulse readings agree.
internal data class ReplayAudit(
    val duplicates: Int, val ambiguous: Int, val outsideWindow: Int,
    val matched: Int, val conflicts: Int, val uncovered: Set<Long>
)

internal fun auditReplay(records: List<HistoricalCandidate>, live: List<Point>, expected: LongRange): ReplayAudit {
    val unique = records.distinct()
    val inWindow = unique.filter { it.epochSecond in expected }
    val reusedIndexes = inWindow.groupBy { it.index }.filterValues { it.size > 1 }.keys
    val overlappingTimes = inWindow.groupBy { it.epochSecond }.filterValues { it.size > 1 }.keys
    val phone = live.groupBy { it.second }
    var matched = 0
    var conflicts = 0
    var ambiguous = 0
    val missing = sortedSetOf<Long>()
    for (r in inWindow) {
        val observed = phone[r.epochSecond]
        when {
            r.index in reusedIndexes || r.epochSecond in overlappingTimes -> ambiguous++
            observed == null -> missing.add(r.epochSecond)
            observed.all { it.bpm == r.bpm } -> matched++
            else -> conflicts++
        }
    }
    return ReplayAudit(records.size - unique.size, ambiguous, unique.size - inWindow.size, matched, conflicts, missing)
}
