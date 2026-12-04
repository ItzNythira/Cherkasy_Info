package com.example

import com.example.data.ScheduleCalculator
import com.example.data.TelegramHtmlParser
import com.example.model.DaySchedule
import com.example.model.KYIV_ZONE
import com.example.model.OutageInterval
import com.example.model.PowerCountdownState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime

class TelegramParserAndCalculatorTest {

    private val referenceNow: ZonedDateTime =
        ZonedDateTime.of(2026, 11, 30, 14, 30, 0, 0, KYIV_ZONE)

    @Test
    fun `parses today and tomorrow schedules with br tags and 24_00 boundary`() {
        val sampleHtml = """
            <html><body>
            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="pat_cherkasyoblenergo/100">
                <div class="tgme_widget_message_text">
                  Шановні споживачі! Попередній графік на 30 листопада:<br/>
                  1.1 00:00 - 02:00<br/>
                  1.2 02:00 - 04:00<br/>
                  2.1 04:00 - 06:00<br/>
                  2.2 06:00 - 08:00<br/>
                  3.1 08:00 - 10:00<br/>
                  3.2 10:00 - 12:00
                </div>
                <time datetime="2026-11-29T18:00:00+00:00"></time>
              </div>
            </div>

            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="pat_cherkasyoblenergo/101">
                <div class="tgme_widget_message_text">
                  Оновлений графік на 30 листопада:<br/>
                  1.1 08:00 – 10:00, 18:00 — 24:00<br/>
                  1.2 10:00 - 12:00<br/>
                  2.1 12:00 - 14:00<br/>
                  2.2 14:00 - 16:00<br/>
                  3.1 16:00 - 18:00<br/>
                  3.2 18:00 - 20:00<br/>
                  4.1 20:00 - 22:00
                </div>
                <time datetime="2026-11-30T08:00:00+00:00"></time>
              </div>
            </div>

            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="pat_cherkasyoblenergo/102">
                <div class="tgme_widget_message_text">
                  Увага! В області застосовано графіки аварійних відключень (ГАВ).
                </div>
                <time datetime="2026-11-30T11:15:00+00:00"></time>
              </div>
            </div>

            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="pat_cherkasyoblenergo/103">
                <div class="tgme_widget_message_text">
                  Графік на 1 грудня по Черкаській області:<br/>
                  1.1 00:00 - 03:00, 15:00 - 18:00<br/>
                  1.2 03:00 - 06:00<br/>
                  2.1 06:00 - 09:00<br/>
                  2.2 09:00 - 12:00<br/>
                  3.1 12:00 - 15:00<br/>
                  3.2 18:00 - 21:00
                </div>
                <time datetime="2026-11-30T12:00:00+00:00"></time>
              </div>
            </div>
            </body></html>
        """.trimIndent()

        val parsed = TelegramHtmlParser.parse(sampleHtml, nowKyiv = referenceNow, fetchedAtMillis = 123456L)

        // Reverse-order newest schedule for Nov 30 should be post 101, not 100
        assertNotNull(parsed.todaySchedule)
        assertEquals("2026-11-30", parsed.todaySchedule?.dateIso)
        assertEquals(
            listOf(OutageInterval(480, 600), OutageInterval(1080, 1440)),
            parsed.todaySchedule?.intervalsFor("1.1")
        )

        // Tomorrow (Dec 1 across month rollover) should be post 103
        assertNotNull(parsed.tomorrowSchedule)
        assertEquals("2026-12-01", parsed.tomorrowSchedule?.dateIso)
        assertEquals(
            listOf(OutageInterval(0, 180), OutageInterval(900, 1080)),
            parsed.tomorrowSchedule?.intervalsFor("1.1")
        )

        // Active ГАВ alert detected
        assertNotNull(parsed.emergencyAlert)
        assertTrue(parsed.emergencyAlert!!.isActive)
        assertEquals("pat_cherkasyoblenergo/102", parsed.emergencyAlert?.postId)

        // Latest posts preserved in reverse order
        assertEquals(4, parsed.latestPosts.size)
        assertEquals("pat_cherkasyoblenergo/103", parsed.latestPosts.first().id)
    }

    @Test
    fun `ignores partial branch notices with fewer than 6 queues`() {
        val html = """
            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="pat_cherkasyoblenergo/200">
                <div class="tgme_widget_message_text">
                  Локальні роботи у Смілі на 30 листопада:<br/>
                  1.1 09:00 - 12:00<br/>
                  1.2 12:00 - 15:00
                </div>
                <time datetime="2026-11-30T07:00:00+00:00"></time>
              </div>
            </div>
        """.trimIndent()

        val parsed = TelegramHtmlParser.parse(html, nowKyiv = referenceNow)
        assertNull(parsed.todaySchedule)
        assertEquals(1, parsed.latestPosts.size)
    }

    @Test
    fun `cancellation notice clears active emergency alert`() {
        val html = """
            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="pat_cherkasyoblenergo/301">
                <div class="tgme_widget_message_text">
                  Застосовано графіки аварійних відключень (ГАВ).
                </div>
                <time datetime="2026-11-30T09:00:00+00:00"></time>
              </div>
            </div>
            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="pat_cherkasyoblenergo/302">
                <div class="tgme_widget_message_text">
                  Аварійні відключення (ГАВ) скасовано. Область повернулася до ГПВ.
                </div>
                <time datetime="2026-11-30T11:00:00+00:00"></time>
              </div>
            </div>
        """.trimIndent()

        val parsed = TelegramHtmlParser.parse(html, nowKyiv = referenceNow)
        assertNull(parsed.emergencyAlert)
    }

    @Test
    fun `calculator computes power on and power off countdown across midnight`() {
        val today = DaySchedule(
            dateIso = "2026-11-30",
            displayDateUk = "30 листопада",
            queues = mapOf("1.1" to listOf(OutageInterval(1320, 1440))), // 22:00 - 24:00
            sourcePostTimeIso = "",
            rawHeader = ""
        )
        val tomorrow = DaySchedule(
            dateIso = "2026-12-01",
            displayDateUk = "1 грудня",
            queues = mapOf("1.1" to listOf(OutageInterval(0, 120))), // 00:00 - 02:00
            sourcePostTimeIso = "",
            rawHeader = ""
        )

        // At 23:00:00 -> Power OFF, continuous across midnight until 02:00 tomorrow (3h = 10800s)
        val at23 = ZonedDateTime.of(2026, 11, 30, 23, 0, 0, 0, KYIV_ZONE)
        val offState = ScheduleCalculator.computeCountdown("1.1", today, tomorrow, at23)
        assertTrue(offState is PowerCountdownState.PowerOffUntilOn)
        val off = offState as PowerCountdownState.PowerOffUntilOn
        assertFalse(off.isPowerOn)
        assertTrue(off.isTomorrow)
        assertEquals(120, off.nextChangeMinute)
        assertEquals(10_800L, off.secondsRemaining)

        // At 21:00:00 -> Power ON, 1h until 22:00 (3600s)
        val at21 = ZonedDateTime.of(2026, 11, 30, 21, 0, 0, 0, KYIV_ZONE)
        val onState = ScheduleCalculator.computeCountdown("1.1", today, tomorrow, at21)
        assertTrue(onState is PowerCountdownState.PowerOnUpcomingOutage)
        val on = onState as PowerCountdownState.PowerOnUpcomingOutage
        assertTrue(on.isPowerOn)
        assertFalse(on.isTomorrow)
        assertEquals(1320, on.nextChangeMinute)
        assertEquals(3_600L, on.secondsRemaining)
    }
}
