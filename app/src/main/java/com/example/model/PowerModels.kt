package com.example.model

import java.time.ZoneId
import java.util.Locale

val KYIV_ZONE: ZoneId = ZoneId.of("Europe/Kyiv")
val UKRAINIAN_LOCALE: Locale = Locale.forLanguageTag("uk-UA")

val ALL_QUEUES: List<String> = listOf(
    "1.1", "1.2",
    "2.1", "2.2",
    "3.1", "3.2",
    "4.1", "4.2",
    "5.1", "5.2",
    "6.1", "6.2"
)

enum class ScheduleDay {
    TODAY,
    TOMORROW
}

data class OutageInterval(
    val startMinute: Int,
    val endMinute: Int
) {
    fun formatRange(): String = "${formatMinuteOfDay(startMinute)} – ${formatMinuteOfDay(endMinute)}"

    fun formatDurationUk(): String =
        formatDurationMinutesUk((endMinute - startMinute).coerceAtLeast(0))
}

data class DaySchedule(
    val dateIso: String,
    val displayDateUk: String,
    val queues: Map<String, List<OutageInterval>>,
    val sourcePostTimeIso: String = "",
    val rawHeader: String = ""
) {
    fun intervalsFor(queue: String): List<OutageInterval> = queues[queue].orEmpty()

    fun totalOutageMinutesFor(queue: String): Int =
        intervalsFor(queue).sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }
}

data class EmergencyAlert(
    val isActive: Boolean,
    val title: String,
    val message: String,
    val publishedDisplayUk: String,
    val postId: String
)

data class GopAlert(
    val isActive: Boolean,
    val text: String,
    val timestampIso: String,
    val targetDateIso: String,
    val isDismissed: Boolean = false
)

data class ChannelPost(
    val id: String,
    val publishedAtIso: String,
    val publishedDisplayUk: String,
    val text: String,
    val isEmergencyNotice: Boolean
)

data class ParsedChannelData(
    val todaySchedule: DaySchedule?,
    val tomorrowSchedule: DaySchedule?,
    val emergencyAlert: EmergencyAlert?,
    val latestPosts: List<ChannelPost>,
    val fetchedAtMillis: Long,
    val gopAlert: GopAlert? = null
)

sealed interface PowerCountdownState {
    val queue: String
    val isPowerOn: Boolean

    data class PowerOnUpcomingOutage(
        override val queue: String,
        val secondsRemaining: Long,
        val nextChangeMinute: Int,
        val progress: Float,
        val isTomorrow: Boolean = false
    ) : PowerCountdownState {
        override val isPowerOn: Boolean = true
    }

    data class PowerOffUntilOn(
        override val queue: String,
        val secondsRemaining: Long,
        val nextChangeMinute: Int,
        val progress: Float,
        val isTomorrow: Boolean = false
    ) : PowerCountdownState {
        override val isPowerOn: Boolean = false
    }

    data class PowerOnNoMoreToday(
        override val queue: String
    ) : PowerCountdownState {
        override val isPowerOn: Boolean = true
    }

    data class NoScheduleAvailable(
        override val queue: String
    ) : PowerCountdownState {
        override val isPowerOn: Boolean = true
    }
}

fun formatMinuteOfDay(minuteOfDay: Int): String {
    val clamped = minuteOfDay.coerceIn(0, 1440)
    if (clamped == 1440) return "24:00"
    val h = clamped / 60
    val m = clamped % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}

fun formatCountdownHms(secondsRemaining: Long): String {
    val safe = secondsRemaining.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

fun formatDurationMinutesUk(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "$h год $m хв"
        h > 0 -> "$h год"
        else -> "$m хв"
    }
}
