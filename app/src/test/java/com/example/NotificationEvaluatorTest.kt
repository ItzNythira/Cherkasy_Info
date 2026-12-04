package com.example

import com.example.model.DaySchedule
import com.example.model.KYIV_ZONE
import com.example.model.OutageInterval
import com.example.model.ParsedChannelData
import com.example.notifications.PowerEventKind
import com.example.notifications.ScheduleNotificationEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime

class NotificationEvaluatorTest {

    private fun buildChannelData(
        todayIntervals: Map<String, List<OutageInterval>> = emptyMap(),
        tomorrowIntervals: Map<String, List<OutageInterval>> = emptyMap()
    ): ParsedChannelData {
        val today = DaySchedule(
            dateIso = "2026-12-02",
            displayDateUk = "2 грудня",
            queues = todayIntervals,
            sourcePostTimeIso = "2026-12-02T08:00:00Z",
            rawHeader = "Графік на 2 грудня"
        )
        val tomorrow = if (tomorrowIntervals.isNotEmpty()) {
            DaySchedule(
                dateIso = "2026-12-03",
                displayDateUk = "3 грудня",
                queues = tomorrowIntervals,
                sourcePostTimeIso = "2026-12-02T18:00:00Z",
                rawHeader = "Графік на 3 грудня"
            )
        } else {
            null
        }
        return ParsedChannelData(
            todaySchedule = today,
            tomorrowSchedule = tomorrow,
            emergencyAlert = null,
            latestPosts = emptyList(),
            fetchedAtMillis = 0L
        )
    }

    @Test
    fun `finds upcoming outage start and end within lead window`() {
        val data = buildChannelData(
            todayIntervals = mapOf(
                "1.1" to listOf(OutageInterval(startMinute = 600, endMinute = 720)), // 10:00 - 12:00
                "2.2" to listOf(OutageInterval(startMinute = 580, endMinute = 605)), // 09:40 - 10:05
                "3.1" to listOf(OutageInterval(startMinute = 600, endMinute = 720))  // not pinned
            )
        )
        val now = ZonedDateTime.of(2026, 12, 2, 9, 50, 0, 0, KYIV_ZONE)

        val events = ScheduleNotificationEvaluator.findPendingEvents(
            channelData = data,
            selectedQueues = setOf("1.1", "2.2"),
            leadMinutes = 15,
            alreadyNotifiedKeys = emptySet(),
            nowKyiv = now
        )

        assertEquals(2, events.size)
        val outageStart = events.first { it.queue == "1.1" }
        assertEquals(PowerEventKind.OUTAGE_START, outageStart.kind)
        assertEquals("10:00", outageStart.eventTimeLabel)
        assertEquals(10, outageStart.minutesUntil)
        assertEquals(
            "⚡ Черга 1.1: вимкнення о 10:00 (через ~10 хв)",
            outageStart.buildTitleAndBody().second
        )

        val outageEnd = events.first { it.queue == "2.2" }
        assertEquals(PowerEventKind.OUTAGE_END, outageEnd.kind)
        assertEquals("10:05", outageEnd.eventTimeLabel)
        assertEquals(15, outageEnd.minutesUntil)
        assertEquals(
            "💡 Черга 2.2: світло увімкнуть о 10:05 (через ~15 хв)",
            outageEnd.buildTitleAndBody().second
        )
    }

    @Test
    fun `skips events already marked as notified`() {
        val data = buildChannelData(
            todayIntervals = mapOf(
                "1.1" to listOf(OutageInterval(startMinute = 600, endMinute = 720))
            )
        )
        val now = ZonedDateTime.of(2026, 12, 2, 9, 50, 0, 0, KYIV_ZONE)

        val firstPass = ScheduleNotificationEvaluator.findPendingEvents(
            channelData = data,
            selectedQueues = setOf("1.1"),
            leadMinutes = 15,
            alreadyNotifiedKeys = emptySet(),
            nowKyiv = now
        )
        assertEquals(1, firstPass.size)

        val secondPass = ScheduleNotificationEvaluator.findPendingEvents(
            channelData = data,
            selectedQueues = setOf("1.1"),
            leadMinutes = 15,
            alreadyNotifiedKeys = setOf(firstPass.first().eventKey),
            nowKyiv = now
        )
        assertTrue(secondPass.isEmpty())
    }

    @Test
    fun `skips midnight boundary when outage continues seamlessly from 24_00 to 00_00`() {
        val data = buildChannelData(
            todayIntervals = mapOf(
                "4.2" to listOf(OutageInterval(startMinute = 1320, endMinute = 1440)) // 22:00 - 24:00
            ),
            tomorrowIntervals = mapOf(
                "4.2" to listOf(OutageInterval(startMinute = 0, endMinute = 120)) // 00:00 - 02:00
            )
        )
        val now = ZonedDateTime.of(2026, 12, 2, 23, 50, 0, 0, KYIV_ZONE)

        val events = ScheduleNotificationEvaluator.findPendingEvents(
            channelData = data,
            selectedQueues = setOf("4.2"),
            leadMinutes = 15,
            alreadyNotifiedKeys = emptySet(),
            nowKyiv = now
        )

        assertTrue(events.isEmpty())
    }
}
