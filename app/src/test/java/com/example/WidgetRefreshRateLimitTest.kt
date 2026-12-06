package com.example

import com.example.widget.WidgetRefreshReceiver
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WidgetRefreshRateLimitTest {

    @Before
    fun setUp() {
        WidgetRefreshReceiver.resetRateLimitForTest()
    }

    @Test
    fun tryAcquireRefreshSlot_blocksDuplicateRequestsWithinFiveSeconds() {
        assertTrue(WidgetRefreshReceiver.tryAcquireRefreshSlot(10_000L))
        assertFalse(WidgetRefreshReceiver.tryAcquireRefreshSlot(11_500L))
        assertFalse(WidgetRefreshReceiver.tryAcquireRefreshSlot(14_999L))
        assertTrue(WidgetRefreshReceiver.tryAcquireRefreshSlot(15_000L))
    }
}
