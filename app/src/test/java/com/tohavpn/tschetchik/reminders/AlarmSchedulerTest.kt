package com.tohavpn.tschetchik.reminders

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class AlarmSchedulerTest {

    @Test
    fun `morning before reminder time schedules today`() {
        val now = LocalDateTime.of(2026, 12, 20, 8, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 20, 9, 0),
            AlarmScheduler.nextTriggerDateTime(now, hour = 9, minute = 0),
        )
    }

    @Test
    fun `exactly at reminder time schedules tomorrow`() {
        val now = LocalDateTime.of(2026, 12, 20, 9, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 21, 9, 0),
            AlarmScheduler.nextTriggerDateTime(now, hour = 9, minute = 0),
        )
    }

    @Test
    fun `after reminder time schedules tomorrow`() {
        val now = LocalDateTime.of(2026, 12, 20, 18, 30)
        assertEquals(
            LocalDateTime.of(2026, 12, 21, 9, 0),
            AlarmScheduler.nextTriggerDateTime(now, hour = 9, minute = 0),
        )
    }

    @Test
    fun `midnight reminder rolls to the next day`() {
        val now = LocalDateTime.of(2026, 12, 31, 23, 59)
        assertEquals(
            LocalDateTime.of(2027, 1, 1, 0, 0),
            AlarmScheduler.nextTriggerDateTime(now, hour = 0, minute = 0),
        )
    }
}
