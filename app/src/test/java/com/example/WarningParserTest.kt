package com.example

import com.example.data.AlertsSitrepParser
import com.example.data.WarningHtmlParser
import com.example.data.WarningRepository
import com.example.model.AirAlertStatus
import com.example.model.AirTargetType
import com.example.model.KYIV_ZONE
import com.example.model.WarningChannelConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime

class WarningParserTest {

    private val nowKyiv: ZonedDateTime = ZonedDateTime.of(2026, 12, 1, 14, 30, 0, 0, KYIV_ZONE)

    @Test
    fun `alerts_in_ua sitrep detects RED with raions in Cherkaska oblast`() {
        val sitrep = """
            # UKRAINE AIR ALERTS SITREP
            ## 1. OVERVIEW
            Active threats reported.
            ## 3. CURRENT WARNING STATUS
            - Kyivska oblast: red (Kyivskyi)
            - Cherkaska oblast: red (Черкаський, Уманський)
            ## 4. RECENT UPDATES
            Updated just now.
        """.trimIndent()

        val status = AlertsSitrepParser.parseCherkasyAlertStatus(sitrep)
        assertTrue(status is AirAlertStatus.Red)
        assertEquals("Черкаський, Уманський", (status as AirAlertStatus.Red).raions)
    }

    @Test
    fun `alerts_in_ua sitrep detects YELLOW with English raions translated`() {
        val sitrep = """
            ## 3. CURRENT WARNING STATUS
            - Черкаська область (Cherkaskyi raion, Zolotoniskyi raion): yellow - UAV threat
        """.trimIndent()

        val status = AlertsSitrepParser.parseCherkasyAlertStatus(sitrep)
        assertTrue(status is AirAlertStatus.Yellow)
        assertEquals("Черкаський, Золотоніський", (status as AirAlertStatus.Yellow).raions)
    }

    @Test
    fun `alerts_in_ua sitrep returns GREEN when Cherkaska oblast is absent from section 3`() {
        val sitrep = """
            ## 1. OVERVIEW
            Cherkaska oblast was cleared earlier.
            ## 3. CURRENT WARNING STATUS
            - Zaporizka oblast: red
            - Dnipropetrovska oblast: yellow
            ## 4. NOTES
            All good in Cherkasy.
        """.trimIndent()

        val status = AlertsSitrepParser.parseCherkasyAlertStatus(sitrep)
        assertEquals(AirAlertStatus.Green, status)
    }

    @Test
    fun `alerts_in_ua sitrep returns Unknown when section 3 is missing`() {
        val malformed = "<html><body>502 Bad Gateway</body></html>"
        assertEquals(
            AirAlertStatus.Unknown,
            AlertsSitrepParser.parseCherkasyAlertStatus(malformed)
        )
    }

    @Test
    fun `alerts_in_ua sitrep detects bracketed yellow and red badges in section 3 while ignoring sections 1 and 2`() {
        val sitrepYellow = """
            ## 1. SITUATION
            Massive missile danger across Ukraine [red].
            ## 2. KEY DATA
            Cherkaska oblast mentioned in national summary.
            ## 3. CURRENT WARNING STATUS
            - **Cherkaska oblast (Черкаська область)**: Уманський р-н [yellow | UAV]
            ## 4. THREAT ACTIVITY
            - No local threats in Cherkasy yet.
        """.trimIndent()

        val statusYellow = AlertsSitrepParser.parseCherkasyAlertStatus(sitrepYellow)
        assertTrue(statusYellow is AirAlertStatus.Yellow)
        assertEquals("Уманський", (statusYellow as AirAlertStatus.Yellow).raions)

        val sitrepRed = """
            ## 3. CURRENT WARNING STATUS
            - **Cherkaska oblast (Черкаська область)** — Черкаський, Смілянський [red]
        """.trimIndent()

        val statusRed = AlertsSitrepParser.parseCherkasyAlertStatus(sitrepRed)
        assertTrue(statusRed is AirAlertStatus.Red)
        assertEquals("Черкаський, Смілянський", (statusRed as AirAlertStatus.Red).raions)
    }

    @Test
    fun `parseCherkasyTargets parses ONLY from section 4 THREAT ACTIVITY and ignores sections 1 and 2`() {
        val sitrep = """
            ## 1. SITUATION
            - [14:00] Крилата ракета над Черкаською областю (summary should be ignored!)
            ## 2. KEY DATA
            - БпЛА (Shahed) поблизу Сміли, Черкаська область (summary should be ignored!)
            ## 3. CURRENT WARNING STATUS
            - **Cherkaska oblast (Черкаська область)**: Черкаський [red]
            ## 4. THREAT ACTIVITY
            - [14:22] БпЛА (Shahed) поблизу Сміли, курс на Черкаси (~185 км/год, висота 1200 м)
            - 14:25 | Реактивний БпЛА | напрямок Умань | ~460 км/год
            - 14:28 Крилата ракета Х-101 у бік Канева
            - 14:29 Shahed UAV near Odesa heading south
        """.trimIndent()

        val targets = AlertsSitrepParser.parseCherkasyTargets(sitrep)
        assertEquals(3, targets.size)

        assertEquals(AirTargetType.SHAHEED_UAV, targets[0].type)
        assertEquals("14:22", targets[0].timeUk)
        assertTrue(targets[0].speedUk.contains("185"))
        assertTrue(targets[0].regionAndAltitudeUk.contains("Сміла"))
        assertTrue(targets[0].regionAndAltitudeUk.contains("1200 м"))

        assertEquals(AirTargetType.JET_UAV, targets[1].type)
        assertTrue(targets[1].speedUk.contains("460"))
        assertTrue(targets[1].regionAndAltitudeUk.contains("Умань"))

        assertEquals(AirTargetType.MISSILE, targets[2].type)
        assertTrue(targets[2].regionAndAltitudeUk.contains("Канів"))
    }

    @Test
    fun `parseCherkasyTargets returns empty list when section 4 has no Cherkasy targets even if section 1 or 2 mentions Cherkasy`() {
        val sitrep = """
            ## 1. SITUATION
            - Черкаська область: БпЛА та ракета в загальному підсумку
            ## 2. KEY DATA
            - Cherkaska oblast: 2 UAVs total
            ## 3. CURRENT WARNING STATUS
            - **Cherkaska oblast (Черкаська область)**: Черкаський [yellow]
            ## 4. THREAT ACTIVITY
            - [14:20] БпЛА курсом на Одесу
        """.trimIndent()

        val targets = AlertsSitrepParser.parseCherkasyTargets(sitrep)
        assertTrue(targets.isEmpty())
    }

    @Test
    fun `threat relevance separates critical alerts from casual channel news`() {
        val channel = WarningChannelConfig("truexacherkasi", "Труха Черкаси", isEnabled = true, isDefault = true)
        val html = """
            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="truexacherkasi/1">
                <div class="tgme_widget_message_text">
                  У міському кабінеті відкрили нову виставку фотографій.
                </div>
                <time datetime="2026-12-01T12:00:00+00:00"></time>
              </div>
            </div>
            <div class="tgme_widget_message_wrap">
              <div class="tgme_widget_message" data-post="truexacherkasi/2">
                <div class="tgme_widget_message_text">
                  Повідомляють про рух шахедів у напрямку Золотоноші, працює ППО.
                </div>
                <time datetime="2026-12-01T12:15:00+00:00"></time>
              </div>
            </div>
        """.trimIndent()

        val posts = WarningHtmlParser.parseChannelPosts(html, channel, nowKyiv = nowKyiv)
        assertEquals(2, posts.size)
        assertTrue(posts[0].isThreatRelevant)
        assertFalse(posts[1].isThreatRelevant)
    }

    @Test
    fun `normalizes custom channel usernames and strips query params`() {
        assertEquals("soniah_hub", WarningRepository.normalizeTelegramUsername("@soniah_hub"))
        assertEquals("soniah_hub", WarningRepository.normalizeTelegramUsername("https://t.me/s/soniah_hub?before=123"))
        assertEquals("https://t.me/s/soniah_hub", WarningRepository.buildChannelUrl("soniah_hub"))
    }
}
