package com.example

import com.example.model.OutageInterval
import com.example.ui.components.TimelineSegment
import com.example.ui.components.buildTimelineSegments
import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineSegmentsTest {

    @Test
    fun buildTimelineSegments_emptyIntervals_returnsFullPowerOnDay() {
        val segments = buildTimelineSegments(emptyList())
        assertEquals(
            listOf(TimelineSegment(0, 1440, isOutage = false)),
            segments
        )
    }

    @Test
    fun buildTimelineSegments_splitsOnAndOffCapsulesWithMidnightBoundaries() {
        val segments = buildTimelineSegments(
            listOf(
                OutageInterval(120, 300),
                OutageInterval(720, 900)
            )
        )
        assertEquals(
            listOf(
                TimelineSegment(0, 120, isOutage = false),
                TimelineSegment(120, 300, isOutage = true),
                TimelineSegment(300, 720, isOutage = false),
                TimelineSegment(720, 900, isOutage = true),
                TimelineSegment(900, 1440, isOutage = false)
            ),
            segments
        )
    }

    @Test
    fun buildTimelineSegments_mergesOverlappingAndAdjacentOutages() {
        val segments = buildTimelineSegments(
            listOf(
                OutageInterval(600, 720),
                OutageInterval(720, 840),
                OutageInterval(0, 120)
            )
        )
        assertEquals(
            listOf(
                TimelineSegment(0, 120, isOutage = true),
                TimelineSegment(120, 600, isOutage = false),
                TimelineSegment(600, 840, isOutage = true),
                TimelineSegment(840, 1440, isOutage = false)
            ),
            segments
        )
    }
}
