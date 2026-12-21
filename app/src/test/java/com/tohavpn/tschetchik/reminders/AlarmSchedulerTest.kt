package com.tohavpn.tschetchik.reminders

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class AlarmSchedulerTest {

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month - 1, day, hour, minute, 0)
        return cal.timeInMillis
    }

    private fun fields(millis: Long): IntArray {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return intArrayOf(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
        )
    }

    @Test
    fun `morning before reminder time schedules today`() {
        val now = millis(2026, 12, 20, 8, 0)
        val trigger = fields(AlarmScheduler.nextTriggerMillis(now, hour = 9, minute = 0))
        assertEquals(listOf(2026, 12, 20, 9, 0), trigger.toList())
    }

    @Test
    fun `exactly at reminder time schedules tomorrow`() {
        val now = millis(2026, 12, 20, 9, 0)
        val trigger = fields(AlarmScheduler.nextTriggerMillis(now, hour = 9, minute = 0))
        assertEquals(listOf(2026, 12, 21, 9, 0), trigger.toList())
    }

    @Test
    fun `after reminder time schedules tomorrow`() {
        val now = millis(2026, 12, 20, 18, 30)
        val trigger = fields(AlarmScheduler.nextTriggerMillis(now, hour = 9, minute = 0))
        assertEquals(listOf(2026, 12, 21, 9, 0), trigger.toList())
    }

    @Test
    fun `midnight reminder rolls to the next day and year`() {
        val now = millis(2026, 12, 31, 23, 59)
        val trigger = fields(AlarmScheduler.nextTriggerMillis(now, hour = 0, minute = 0))
        assertEquals(listOf(2027, 1, 1, 0, 0), trigger.toList())
    }
}
