package com.example

import com.example.ui.components.formatQueueSelectorLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueSelectorLabelTest {

    @Test
    fun `formats empty queue selection`() {
        assertEquals("Обрати чергу", formatQueueSelectorLabel(emptyList()))
    }

    @Test
    fun `formats single queue selection`() {
        assertEquals("Черга 1.1", formatQueueSelectorLabel(listOf("1.1")))
    }

    @Test
    fun `formats two or three queues in canonical order`() {
        assertEquals("Черги 3.1, 6.1", formatQueueSelectorLabel(listOf("6.1", "3.1")))
        assertEquals("Черги 1.1, 2.2, 4.1", formatQueueSelectorLabel(listOf("1.1", "2.2", "4.1")))
    }

    @Test
    fun `collapses four or more queues to count format`() {
        assertEquals(
            "Обрано черг: 4",
            formatQueueSelectorLabel(listOf("1.1", "2.1", "3.2", "5.1"))
        )
        assertEquals(
            "Обрано черг: 6",
            formatQueueSelectorLabel(listOf("1.1", "1.2", "2.1", "3.1", "4.2", "6.2"))
        )
    }
}
