package com.example.notifications

import com.example.model.ALL_QUEUES
import com.example.model.GopAlert
import com.example.model.KYIV_ZONE
import com.example.model.ParsedChannelData
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.Locale

enum class PowerEventKind {
    OUTAGE_START,
    OUTAGE_END
}

data class PendingPowerNotification(
    val eventKey: String,
    val queue: String,
    val kind: PowerEventKind,
    val eventTimeLabel: String,
    val minutesUntil: Int
) {
    fun buildTitleAndBody(): Pair<String, String> {
        val body = when (kind) {
            PowerEventKind.OUTAGE_START -> {
                "⚡ Черга $queue: вимкнення о $eventTimeLabel (через ~$minutesUntil хв)"
            }
            PowerEventKind.OUTAGE_END -> {
                "💡 Черга $queue: світло увімкнуть о $eventTimeLabel (через ~$minutesUntil хв)"
            }
        }
        val title = when (kind) {
            PowerEventKind.OUTAGE_START -> "Попередження про вимкнення"
            PowerEventKind.OUTAGE_END -> "Скоро увімкнення світла"
        }
        return title to body
    }
}

data class PendingGopNotification(
    val eventKey: String,
    val title: String,
    val body: String
)

object ScheduleNotificationEvaluator {

    private const val SECONDS_IN_DAY = 86_400L

    fun findPendingGopNotification(
        gopAlert: GopAlert?,
        alreadyNotifiedKeys: Set<String>,
        nowKyiv: ZonedDateTime = ZonedDateTime.now(KYIV_ZONE)
    ): PendingGopNotification? {
        if (gopAlert == null || !gopAlert.isActive || gopAlert.timestampIso.isBlank()) {
            return null
        }

        val targetDate = runCatching { LocalDate.parse(gopAlert.targetDateIso) }.getOrNull()
        val today = nowKyiv.toLocalDate()
        if (targetDate != null && today.isAfter(targetDate)) {
            return null
        }

        val key = "gop_alert_${gopAlert.timestampIso}"
        if (key in alreadyNotifiedKeys) {
            return null
        }

        return PendingGopNotification(
            eventKey = key,
            title = "Графік обмеження потужності (ГОП)",
            body = "🏭 Введено ГОП: обмеження потужності для непобутових споживачів (підприємств). Графіки для населення діють окремо."
        )
    }

    fun findPendingEvents(
        channelData: ParsedChannelData?,
        selectedQueues: Set<String>,
        leadMinutes: Int,
        alreadyNotifiedKeys: Set<String>,
        nowKyiv: ZonedDateTime = ZonedDateTime.now(KYIV_ZONE)
    ): List<PendingPowerNotification> {
        if (channelData == null || selectedQueues.isEmpty() || leadMinutes <= 0) {
            return emptyList()
        }

        val today = nowKyiv.toLocalDate()
        val todayIso = today.toString()
        val tomorrowIso = today.plusDays(1).toString()

        val resolvedToday = when {
            channelData.todaySchedule?.dateIso == todayIso -> channelData.todaySchedule
            channelData.tomorrowSchedule?.dateIso == todayIso -> channelData.tomorrowSchedule
            else -> null
        }
        val resolvedTomorrow = when {
            channelData.tomorrowSchedule?.dateIso == tomorrowIso -> channelData.tomorrowSchedule
            else -> null
        }

        val nowSecondOfDay = (nowKyiv.hour * 60L + nowKyiv.minute) * 60L + nowKyiv.second
        val maxLeadSeconds = leadMinutes * 60L
        val orderedQueues = ALL_QUEUES.filter { it in selectedQueues }

        val pending = mutableListOf<PendingPowerNotification>()

        for (queue in orderedQueues) {
            val todayIntervals = resolvedToday?.intervalsFor(queue).orEmpty()
            val tomorrowIntervals = resolvedTomorrow?.intervalsFor(queue).orEmpty()

            val todayContinuesAcrossMidnight = todayIntervals.lastOrNull()?.endMinute == 1440 &&
                tomorrowIntervals.firstOrNull()?.startMinute == 0

            if (resolvedToday != null) {
                for (interval in todayIntervals) {
                    val startSecondsUntil = interval.startMinute * 60L - nowSecondOfDay
                    if (startSecondsUntil in 1L..maxLeadSeconds) {
                        val key = "${todayIso}_${queue}_OFF_${interval.startMinute}"
                        if (key !in alreadyNotifiedKeys) {
                            pending.add(
                                PendingPowerNotification(
                                    eventKey = key,
                                    queue = queue,
                                    kind = PowerEventKind.OUTAGE_START,
                                    eventTimeLabel = formatMinute(interval.startMinute),
                                    minutesUntil = secondsToCeilMinutes(startSecondsUntil)
                                )
                            )
                        }
                    }

                    val skipMidnightEnd = interval.endMinute == 1440 && todayContinuesAcrossMidnight
                    if (!skipMidnightEnd) {
                        val endSecondsUntil = interval.endMinute * 60L - nowSecondOfDay
                        if (endSecondsUntil in 1L..maxLeadSeconds) {
                            val key = "${todayIso}_${queue}_ON_${interval.endMinute}"
                            if (key !in alreadyNotifiedKeys) {
                                pending.add(
                                    PendingPowerNotification(
                                        eventKey = key,
                                        queue = queue,
                                        kind = PowerEventKind.OUTAGE_END,
                                        eventTimeLabel = formatMinute(interval.endMinute),
                                        minutesUntil = secondsToCeilMinutes(endSecondsUntil)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (resolvedTomorrow != null) {
                for (interval in tomorrowIntervals) {
                    val skipMidnightStart = interval.startMinute == 0 && todayContinuesAcrossMidnight
                    if (!skipMidnightStart) {
                        val startSecondsUntil = (SECONDS_IN_DAY + interval.startMinute * 60L) - nowSecondOfDay
                        if (startSecondsUntil in 1L..maxLeadSeconds) {
                            val key = "${tomorrowIso}_${queue}_OFF_${interval.startMinute}"
                            if (key !in alreadyNotifiedKeys) {
                                pending.add(
                                    PendingPowerNotification(
                                        eventKey = key,
                                        queue = queue,
                                        kind = PowerEventKind.OUTAGE_START,
                                        eventTimeLabel = formatMinute(interval.startMinute),
                                        minutesUntil = secondsToCeilMinutes(startSecondsUntil)
                                    )
                                )
                            }
                        }
                    }

                    val endSecondsUntil = (SECONDS_IN_DAY + interval.endMinute * 60L) - nowSecondOfDay
                    if (endSecondsUntil in 1L..maxLeadSeconds) {
                        val key = "${tomorrowIso}_${queue}_ON_${interval.endMinute}"
                        if (key !in alreadyNotifiedKeys) {
                            pending.add(
                                PendingPowerNotification(
                                    eventKey = key,
                                    queue = queue,
                                    kind = PowerEventKind.OUTAGE_END,
                                    eventTimeLabel = formatMinute(interval.endMinute),
                                    minutesUntil = secondsToCeilMinutes(endSecondsUntil)
                                )
                            )
                        }
                    }
                }
            }
        }

        return pending
    }

    private fun secondsToCeilMinutes(seconds: Long): Int {
        return ((seconds + 59L) / 60L).toInt().coerceAtLeast(1)
    }

    private fun formatMinute(minuteOfDay: Int): String {
        val clamped = minuteOfDay.coerceIn(0, 1440)
        if (clamped == 1440) return "00:00"
        val h = clamped / 60
        val m = clamped % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }
}
