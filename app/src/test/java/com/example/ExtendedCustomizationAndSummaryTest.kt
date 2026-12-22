package com.example

import com.example.data.CURATED_POWER_PALETTES
import com.example.data.EXT_CUSTOM_PALETTE_ID
import com.example.data.ExtendedUiState
import com.example.data.MAX_QUEUE_ALIAS_LENGTH
import com.example.data.computeDailyOutageSummary
import com.example.data.decodeQueueAliases
import com.example.data.detectMatchingPaletteId
import com.example.data.encodeQueueAliases
import com.example.data.formatScheduleShareText
import com.example.data.resolveExtendedOffPalette
import com.example.data.resolveExtendedOnPalette
import com.example.data.resolveExtendedWarningPalette
import com.example.data.sanitizeQueueAlias
import com.example.model.DaySchedule
import com.example.model.OutageInterval
import com.example.ui.components.formatQueueSelectorLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtendedCustomizationAndSummaryTest {

    @Test
    fun computeSummary_mergesOverlappingIntervalsAndCalculatesPercentages() {
        val intervals = listOf(
            OutageInterval(startMinute = 120, endMinute = 300), // 3h
            OutageInterval(startMinute = 240, endMinute = 420), // overlaps -> merged 120..420 = 5h
            OutageInterval(startMinute = 900, endMinute = 1080) // 3h
        )

        val summary = computeDailyOutageSummary(intervals)

        assertEquals(480, summary.outageMinutes)
        assertEquals(960, summary.powerOnMinutes)
        assertEquals(33, summary.outagePercent)
        assertEquals(67, summary.powerOnPercent)
        assertEquals(2, summary.outageCount)
        assertEquals(300, summary.longestIntervalMinutes)
    }

    @Test
    fun computeSummary_noOutagesReturnsAllDayOn() {
        val summary = computeDailyOutageSummary(emptyList())

        assertEquals(0, summary.outageMinutes)
        assertEquals(1440, summary.powerOnMinutes)
        assertEquals(0, summary.outagePercent)
        assertEquals(100, summary.powerOnPercent)
        assertEquals(0, summary.outageCount)
        assertEquals(0, summary.longestIntervalMinutes)
    }

    @Test
    fun computeSummary_clampsBoundsAndIgnoresInvalidIntervals() {
        val intervals = listOf(
            OutageInterval(startMinute = -30, endMinute = 60),
            OutageInterval(startMinute = 500, endMinute = 400),
            OutageInterval(startMinute = 1400, endMinute = 1500)
        )

        val summary = computeDailyOutageSummary(intervals)

        assertEquals(100, summary.outageMinutes)
        assertEquals(1340, summary.powerOnMinutes)
        assertEquals(2, summary.outageCount)
        assertEquals(60, summary.longestIntervalMinutes)
    }

    @Test
    fun formatShareText_includesAliasIntervalsAndTotals() {
        val day = DaySchedule(
            dateIso = "2026-12-22",
            displayDateUk = "22 грудня",
            queues = mapOf(
                "1.1" to listOf(
                    OutageInterval(startMinute = 480, endMinute = 660),
                    OutageInterval(startMinute = 1020, endMinute = 1200)
                )
            )
        )

        val text = formatScheduleShareText(queue = "1.1", alias = "Дім", daySchedule = day)

        assertTrue(text.contains("Черга 1.1 (Дім) — 22 грудня"))
        assertTrue(text.contains("08:00–11:00") || text.contains("08:00 - 11:00") || text.contains("08:00"))
        assertTrue(text.contains("17:00"))
        assertTrue(text.contains("Без світла:"))
        assertTrue(text.contains("Зі світлом:"))
        assertTrue(text.contains("Черкаси Info+"))
    }

    @Test
    fun formatShareText_noOutagesDisplaysAllDayMessage() {
        val day = DaySchedule(
            dateIso = "2026-12-22",
            displayDateUk = "22 грудня",
            queues = mapOf("2.1" to emptyList())
        )

        val text = formatScheduleShareText(queue = "2.1", alias = null, daySchedule = day)

        assertTrue(text.contains("Черга 2.1 — 22 грудня"))
        assertTrue(text.contains("Відключень не заплановано"))
        assertFalse(text.contains("null"))
    }

    @Test
    fun sanitizeQueueAlias_trimsCollapsesSpacesAndEnforcesMaxLength() {
        assertEquals("Мій дім", sanitizeQueueAlias("  Мій   дім  "))
        val tooLong = "А".repeat(MAX_QUEUE_ALIAS_LENGTH + 15)
        assertEquals(MAX_QUEUE_ALIAS_LENGTH, sanitizeQueueAlias(tooLong).length)
    }

    @Test
    fun encodeAndDecodeQueueAliases_filtersUnknownQueuesAndBlankValues() {
        val raw = mapOf(
            "1.1" to "Дім",
            "3.2" to "  Робота  ",
            "4.1" to "   ",
            "9.9" to "Неіснуюча"
        )
        val encoded = encodeQueueAliases(raw)
        val decoded = decodeQueueAliases(encoded)

        assertEquals(mapOf("1.1" to "Дім", "3.2" to "Робота"), decoded)
    }

    @Test
    fun detectMatchingPaletteId_matchesCuratedOrFallsBackToCustom() {
        val dnipro = CURATED_POWER_PALETTES.first { it.id == "dnipro" }
        assertEquals(
            "dnipro",
            detectMatchingPaletteId(dnipro.onHex, dnipro.warningHex, dnipro.offHex)
        )
        assertEquals(
            EXT_CUSTOM_PALETTE_ID,
            detectMatchingPaletteId("#123456", dnipro.warningHex, dnipro.offHex)
        )
    }

    @Test
    fun resolveExtendedPalettes_handlesInvalidHexAndReturnsValidColors() {
        val broken = ExtendedUiState(
            powerOnHex = "INVALID",
            powerWarningHex = "ZZZ",
            powerOffHex = ""
        )
        val onDark = resolveExtendedOnPalette(broken, isDarkTheme = true)
        val warnLight = resolveExtendedWarningPalette(broken, isDarkTheme = false)
        val offDark = resolveExtendedOffPalette(broken, isDarkTheme = true)

        assertTrue(onDark.accent.alpha == 1f)
        assertTrue(warnLight.onAccent.alpha == 1f)
        assertTrue(offDark.container.alpha == 1f)
    }

    @Test
    fun formatQueueSelectorLabel_supportsAliases() {
        assertEquals(
            "Черга 1.1 • Дім",
            formatQueueSelectorLabel(listOf("1.1"), mapOf("1.1" to "Дім"))
        )
        assertEquals(
            "Черги Дім, 2.1",
            formatQueueSelectorLabel(listOf("2.1", "1.1"), mapOf("1.1" to "Дім"))
        )
        assertEquals(
            "Черга 1.1",
            formatQueueSelectorLabel(listOf("1.1"))
        )
    }
}
