package com.example

import com.example.data.PowerRepository
import com.example.data.TelegramHtmlParser
import com.example.model.GopAlert
import com.example.model.KYIV_ZONE
import com.example.model.OutageInterval
import com.example.notifications.ScheduleNotificationEvaluator
import com.example.ui.components.shouldShowGopBanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZonedDateTime

class GopAlertTest {

    private val referenceNow: ZonedDateTime =
        ZonedDateTime.of(2026, 12, 3, 18, 0, 0, 0, KYIV_ZONE)

    @Test
    fun `parses GOP announcement with target date independently without affecting GPV schedules`() {
        val html = """
            <html><body>
            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="pat_cherkasyoblenergo/201">
                <div class="tgme_widget_message_text">
                  Графік погодинних відключень на 3 грудня:<br/>
                  1.1 08:00 - 10:00<br/>
                  1.2 10:00 - 12:00<br/>
                  2.1 12:00 - 14:00<br/>
                  2.2 14:00 - 16:00<br/>
                  3.1 16:00 - 18:00<br/>
                  3.2 18:00 - 20:00
                </div>
                <time datetime="2026-12-03T07:00:00+02:00"></time>
              </div>
            </div>
            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="pat_cherkasyoblenergo/202">
                <div class="tgme_widget_message_text">
                  Відповідно до команди НЕК "Укренерго" для промисловості та бізнесу Черкаської області 4 грудня з 00:00 до 24:00 будуть застосовані графіки обмеження потужності (ГОП).
                </div>
                <time datetime="2026-12-03T17:30:00+02:00"></time>
              </div>
            </div>
            </body></html>
        """.trimIndent()

        val parsed = TelegramHtmlParser.parse(html, nowKyiv = referenceNow)

        // Household GPV schedules remain completely intact
        assertNotNull(parsed.todaySchedule)
        assertEquals(listOf(OutageInterval(480, 600)), parsed.todaySchedule?.intervalsFor("1.1"))
        assertNull(parsed.emergencyAlert)

        // Isolated GOP alert parsed cleanly
        val gop = parsed.gopAlert
        assertNotNull(gop)
        assertTrue(gop!!.isActive)
        assertEquals("2026-12-04", gop.targetDateIso)
        assertTrue(gop.timestampIso.startsWith("2026-12-03T17:30"))
        assertFalse(gop.isDismissed)
    }

    @Test
    fun `falls back to publication date in Kyiv timezone when GOP post omits date`() {
        val html = """
            <html><body>
            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="pat_cherkasyoblenergo/203">
                <div class="tgme_widget_message_text">
                  Повідомляємо про запровадження обмеження електричної потужності для підприємств. Графіки діятимуть до кінця доби.
                </div>
                <time datetime="2026-12-03T22:30:00+00:00"></time>
              </div>
            </div>
            </body></html>
        """.trimIndent()

        // 22:30 UTC == 00:30 next day (2026-12-04) in Europe/Kyiv (+02:00)
        val parsed = TelegramHtmlParser.parse(html, nowKyiv = referenceNow)
        val gop = parsed.gopAlert
        assertNotNull(gop)
        assertEquals("2026-12-04", gop!!.targetDateIso)
    }

    @Test
    fun `banner visibility checks active day, day before, auto expiry, and dismissal`() {
        val gop = GopAlert(
            isActive = true,
            text = "4 грудня з 00:00 до 24:00 будуть застосовані графіки обмеження потужності (ГОП).",
            timestampIso = "2026-12-03T17:30:00+02:00",
            targetDateIso = "2026-12-04",
            isDismissed = false
        )

        assertFalse(shouldShowGopBanner(gop, LocalDate.of(2026, 12, 2)))
        assertTrue(shouldShowGopBanner(gop, LocalDate.of(2026, 12, 3))) // day before
        assertTrue(shouldShowGopBanner(gop, LocalDate.of(2026, 12, 4))) // active day
        assertFalse(shouldShowGopBanner(gop, LocalDate.of(2026, 12, 5))) // auto-expired
        assertFalse(shouldShowGopBanner(gop.copy(isDismissed = true), LocalDate.of(2026, 12, 4)))
    }

    @Test
    fun `repository merge preserves dismissal for equal or older timestamp and resets on newer`() {
        val existing = GopAlert(
            isActive = true,
            text = "Старий текст",
            timestampIso = "2026-12-03T17:30:00+02:00",
            targetDateIso = "2026-12-04",
            isDismissed = true
        )
        val older = existing.copy(text = "Ще старіше", timestampIso = "2026-12-03T12:00:00+02:00", isDismissed = false)
        val sameTs = existing.copy(isDismissed = false)
        val newer = existing.copy(text = "Новий текст", timestampIso = "2026-12-04T16:00:00+02:00", targetDateIso = "2026-12-05", isDismissed = false)

        assertEquals(existing, PowerRepository.mergeGopAlert(existing, older))
        assertTrue(PowerRepository.mergeGopAlert(existing, sameTs)!!.isDismissed)
        val updated = PowerRepository.mergeGopAlert(existing, newer)!!
        assertEquals("2026-12-05", updated.targetDateIso)
        assertFalse(updated.isDismissed)
    }

    @Test
    fun `evaluates deduplicated GOP notification and skips expired or already notified`() {
        val gop = GopAlert(
            isActive = true,
            text = "4 грудня з 00:00 до 24:00 будуть застосовані графіки обмеження потужності (ГОП).",
            timestampIso = "2026-12-03T17:30:00+02:00",
            targetDateIso = "2026-12-04",
            isDismissed = false
        )

        val pending = ScheduleNotificationEvaluator.findPendingGopNotification(
            gopAlert = gop,
            alreadyNotifiedKeys = emptySet(),
            nowKyiv = referenceNow
        )
        assertNotNull(pending)
        assertEquals("gop_alert_2026-12-03T17:30:00+02:00", pending!!.eventKey)
        assertEquals(
            "🏭 Введено ГОП: обмеження потужності для непобутових споживачів (підприємств). Графіки для населення діють окремо.",
            pending.body
        )

        // Deduplicated when key is already stored
        assertNull(
            ScheduleNotificationEvaluator.findPendingGopNotification(
                gopAlert = gop,
                alreadyNotifiedKeys = setOf(pending.eventKey),
                nowKyiv = referenceNow
            )
        )

        // Suppressed once target date has passed
        assertNull(
            ScheduleNotificationEvaluator.findPendingGopNotification(
                gopAlert = gop,
                alreadyNotifiedKeys = emptySet(),
                nowKyiv = ZonedDateTime.of(2026, 12, 5, 8, 0, 0, 0, KYIV_ZONE)
            )
        )
    }
}
