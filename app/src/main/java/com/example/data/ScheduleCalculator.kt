package com.example.data

import com.example.model.DaySchedule
import com.example.model.KYIV_ZONE
import com.example.model.OutageInterval
import com.example.model.PowerCountdownState
import java.time.ZonedDateTime

object ScheduleCalculator {

    private const val SECONDS_IN_DAY = 86_400L

    fun computeCountdown(
        queue: String,
        todaySchedule: DaySchedule?,
        tomorrowSchedule: DaySchedule?,
        nowKyiv: ZonedDateTime = ZonedDateTime.now(KYIV_ZONE)
    ): PowerCountdownState {
        if (todaySchedule == null) {
            return PowerCountdownState.NoScheduleAvailable(queue)
        }

        val todayIntervals = todaySchedule.intervalsFor(queue)
        val tomorrowIntervals = tomorrowSchedule?.intervalsFor(queue).orEmpty()

        val nowMinute = nowKyiv.hour * 60 + nowKyiv.minute
        val nowSecondOfDay = nowMinute * 60L + nowKyiv.second

        // Check if currently inside an outage interval today
        val activeOutage = todayIntervals.firstOrNull { interval ->
            nowMinute >= interval.startMinute && nowMinute < interval.endMinute
        }

        if (activeOutage != null) {
            val startSec = activeOutage.startMinute * 60L
            // Handle continuous midnight outage if today ends at 24:00 (1440) and tomorrow starts at 00:00 (0)
            val continuousTomorrowEnd = if (activeOutage.endMinute == 1440) {
                tomorrowIntervals.firstOrNull { it.startMinute == 0 }?.endMinute
            } else {
                null
            }

            val targetSec = if (continuousTomorrowEnd != null) {
                SECONDS_IN_DAY + continuousTomorrowEnd * 60L
            } else {
                activeOutage.endMinute * 60L
            }

            val totalDurationSec = (targetSec - startSec).coerceAtLeast(1L)
            val elapsedSec = (nowSecondOfDay - startSec).coerceIn(0L, totalDurationSec)
            val remainingSec = (targetSec - nowSecondOfDay).coerceAtLeast(0L)
            val progress = (elapsedSec.toFloat() / totalDurationSec.toFloat()).coerceIn(0f, 1f)

            return PowerCountdownState.PowerOffUntilOn(
                queue = queue,
                secondsRemaining = remainingSec,
                nextChangeMinute = continuousTomorrowEnd ?: activeOutage.endMinute,
                progress = progress,
                isTomorrow = continuousTomorrowEnd != null
            )
        }

        // Currently power is ON: find next outage today
        val nextOutageToday = todayIntervals.firstOrNull { it.startMinute > nowMinute }
        if (nextOutageToday != null) {
            val previousOutageEndMinute = todayIntervals
                .lastOrNull { it.endMinute <= nowMinute }
                ?.endMinute ?: 0

            val startSec = previousOutageEndMinute * 60L
            val targetSec = nextOutageToday.startMinute * 60L
            val totalDurationSec = (targetSec - startSec).coerceAtLeast(1L)
            val elapsedSec = (nowSecondOfDay - startSec).coerceIn(0L, totalDurationSec)
            val remainingSec = (targetSec - nowSecondOfDay).coerceAtLeast(0L)
            val progress = (elapsedSec.toFloat() / totalDurationSec.toFloat()).coerceIn(0f, 1f)

            return PowerCountdownState.PowerOnUpcomingOutage(
                queue = queue,
                secondsRemaining = remainingSec,
                nextChangeMinute = nextOutageToday.startMinute,
                progress = progress,
                isTomorrow = false
            )
        }

        // No more outages today: check if tomorrow has a schedule with an upcoming outage
        val firstOutageTomorrow = tomorrowIntervals.firstOrNull()
        if (firstOutageTomorrow != null) {
            val previousOutageEndMinute = todayIntervals.lastOrNull()?.endMinute ?: 0
            val startSec = previousOutageEndMinute * 60L
            val targetSec = SECONDS_IN_DAY + firstOutageTomorrow.startMinute * 60L
            val totalDurationSec = (targetSec - startSec).coerceAtLeast(1L)
            val elapsedSec = (nowSecondOfDay - startSec).coerceIn(0L, totalDurationSec)
            val remainingSec = (targetSec - nowSecondOfDay).coerceAtLeast(0L)
            val progress = (elapsedSec.toFloat() / totalDurationSec.toFloat()).coerceIn(0f, 1f)

            return PowerCountdownState.PowerOnUpcomingOutage(
                queue = queue,
                secondsRemaining = remainingSec,
                nextChangeMinute = firstOutageTomorrow.startMinute,
                progress = progress,
                isTomorrow = true
            )
        }

        return PowerCountdownState.PowerOnNoMoreToday(queue)
    }

    fun isPowerCurrentlyOn(
        queue: String,
        todaySchedule: DaySchedule?,
        nowKyiv: ZonedDateTime = ZonedDateTime.now(KYIV_ZONE)
    ): Boolean {
        if (todaySchedule == null) return true
        val nowMinute = nowKyiv.hour * 60 + nowKyiv.minute
        val intervals: List<OutageInterval> = todaySchedule.intervalsFor(queue)
        return intervals.none { nowMinute >= it.startMinute && nowMinute < it.endMinute }
    }
}
