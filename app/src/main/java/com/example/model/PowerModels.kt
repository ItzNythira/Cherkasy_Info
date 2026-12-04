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

/**
 * Outage interval represented as minutes from midnight (0..1440).
 * 1440 represents 24:00 (end of day).
 */
data class OutageInterval(
    val startMinute: Int,
    val endMinute: Int
) {
    val durationMinutes: Int
        get() = (endMinute - startMinute).coerceAtLeast(0)

    fun formatStart(): String = formatMinuteOfDay(startMinute)
    fun formatEnd(): String = formatMinuteOfDay(endMinute)
    fun formatRange(): String = "${formatStart()} – ${formatEnd()}"

    fun formatDurationUk(): String = formatDurationMinutesUk(durationMinutes)
}

fun formatMinuteOfDay(minute: Int): String {
    val clamped = minute.coerceIn(0, 1440)
    val h = clamped / 60
    val m = clamped % 60
    return String.format(Locale.US, "%02d:%02d", h, m)
}

fun formatDurationMinutesUk(totalMinutes: Int): String {
    val safeMinutes = totalMinutes.coerceAtLeast(0)
    val hours = safeMinutes / 60
    val mins = safeMinutes % 60
    return when {
        hours > 0 && mins > 0 -> "$hours год $mins хв"
        hours > 0 -> "$hours год"
        else -> "$mins хв"
    }
}

fun formatCountdownHms(totalSeconds: Long): String {
    val clamped = totalSeconds.coerceAtLeast(0L)
    val hours = clamped / 3600L
    val minutes = (clamped % 3600L) / 60L
    val seconds = clamped % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

data class DaySchedule(
    val dateIso: String,
    val displayDateUk: String,
    val queues: Map<String, List<OutageInterval>>,
    val sourcePostTimeIso: String,
    val rawHeader: String
) {
    fun intervalsFor(queue: String): List<OutageInterval> = queues[queue].orEmpty()

    fun totalOutageMinutesFor(queue: String): Int =
        intervalsFor(queue).sumOf { it.durationMinutes }
}

data class ChannelPost(
    val id: String,
    val publishedAtIso: String,
    val publishedDisplayUk: String,
    val text: String,
    val isEmergencyNotice: Boolean
)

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
    val targetDateIso: String, // YYYY-MM-DD
    val isDismissed: Boolean = false
)

data class ParsedChannelData(
    val todaySchedule: DaySchedule?,
    val tomorrowSchedule: DaySchedule?,
    val emergencyAlert: EmergencyAlert?,
    val latestPosts: List<ChannelPost>,
    val fetchedAtMillis: Long,
    val gopAlert: GopAlert? = null
)

enum class ScheduleDay {
    TODAY,
    TOMORROW
}

sealed interface PowerCountdownState {
    val queue: String
    val isPowerOn: Boolean

    data class PowerOnUpcomingOutage(
        override val queue: String,
        val secondsRemaining: Long,
        val nextChangeMinute: Int,
        val progress: Float,
        val isTomorrow: Boolean
    ) : PowerCountdownState {
        override val isPowerOn: Boolean = true
    }

    data class PowerOnNoMoreToday(
        override val queue: String
    ) : PowerCountdownState {
        override val isPowerOn: Boolean = true
    }

    data class PowerOffUntilOn(
        override val queue: String,
        val secondsRemaining: Long,
        val nextChangeMinute: Int,
        val progress: Float,
        val isTomorrow: Boolean
    ) : PowerCountdownState {
        override val isPowerOn: Boolean = false
    }

    data class NoScheduleAvailable(
        override val queue: String
    ) : PowerCountdownState {
        override val isPowerOn: Boolean = true
    }
}
