package com.example.data

import com.example.model.DaySchedule
import com.example.model.OutageInterval
import com.example.model.formatDurationMinutesUk
import kotlin.math.roundToInt

data class DailyOutageSummary(
    val outageMinutes: Int,
    val powerOnMinutes: Int,
    val outagePercent: Int,
    val powerOnPercent: Int,
    val outageCount: Int,
    val longestIntervalMinutes: Int
)

fun computeDailyOutageSummary(intervals: List<OutageInterval>): DailyOutageSummary {
    val merged = mutableListOf<Pair<Int, Int>>()
    intervals
        .map { it.startMinute.coerceIn(0, 1440) to it.endMinute.coerceIn(0, 1440) }
        .filter { (start, end) -> end > start }
        .sortedBy { it.first }
        .forEach { (start, end) ->
            val last = merged.lastOrNull()
            if (last != null && start <= last.second) {
                merged[merged.lastIndex] = last.first to maxOf(last.second, end)
            } else {
                merged.add(start to end)
            }
        }

    val totalOutage = merged.sumOf { (start, end) -> end - start }.coerceIn(0, 1440)
    val totalOn = (1440 - totalOutage).coerceIn(0, 1440)
    val outagePct = ((totalOutage / 1440f) * 100f).roundToInt().coerceIn(0, 100)
    val onPct = (100 - outagePct).coerceIn(0, 100)
    val longest = merged.maxOfOrNull { (start, end) -> end - start } ?: 0

    return DailyOutageSummary(
        outageMinutes = totalOutage,
        powerOnMinutes = totalOn,
        outagePercent = outagePct,
        powerOnPercent = onPct,
        outageCount = merged.size,
        longestIntervalMinutes = longest
    )
}

fun formatScheduleShareText(
    queue: String,
    alias: String?,
    daySchedule: DaySchedule
): String {
    val intervals = daySchedule.intervalsFor(queue)
    val summary = computeDailyOutageSummary(intervals)
    val cleanAlias = alias?.trim()?.takeIf { it.isNotEmpty() }
    val titleQueue = if (cleanAlias != null) {
        "Черга $queue ($cleanAlias)"
    } else {
        "Черга $queue"
    }

    val builder = StringBuilder()
    builder.appendLine("⚡ $titleQueue — ${daySchedule.displayDateUk}")
    if (intervals.isEmpty()) {
        builder.appendLine("• Відключень не заплановано (уся доба зі світлом)")
    } else {
        intervals.forEach { interval ->
            builder.appendLine("• ${interval.formatRange()} (${interval.formatDurationUk()})")
        }
        builder.appendLine(
            "Без світла: ${formatDurationMinutesUk(summary.outageMinutes)} • Зі світлом: ${formatDurationMinutesUk(summary.powerOnMinutes)}"
        )
    }
    builder.append("(Черкаси Info+)")
    return builder.toString()
}
