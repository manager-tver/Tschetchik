package com.tohavpn.tschetchik.domain

import java.time.LocalDate
import java.time.YearMonth

/** Plain schedule of one service, used by the reminder engine (no Room/Android types). */
data class ServiceSchedule(
    val id: Long,
    val name: String,
    val hasMeter: Boolean,
    val enabled: Boolean,
    val recordReminderEnabled: Boolean,
    val recordStartDay: Int,
    val recordEndDay: Int,
    val payReminderEnabled: Boolean,
    val payStartDay: Int,
    val payEndDay: Int,
)

/** Whether readings were recorded and the bill was paid for one month. */
data class MonthStatus(
    val recorded: Boolean = false,
    val paid: Boolean = false,
) {
    companion object {
        val EMPTY = MonthStatus(recorded = false, paid = false)
    }
}

/** One meter reading point in plain form (for consumption calculations and tests). */
data class ReadingPoint(
    val meterId: Long,
    val yearMonth: YearMonth,
    val value: Double,
)

enum class ReminderKind {
    /** First day of the recording period. */
    RECORD,

    /** Last day of the recording period and readings are still missing. */
    RECORD_REPEAT,

    /** First day of the payment period. */
    PAY_START,

    /** Last day of the payment period and it is still not marked as paid. */
    PAY_LAST_DAY,
}

data class Reminder(
    val serviceId: Long,
    val serviceName: String,
    val kind: ReminderKind,
    val date: LocalDate,
    val message: String,
)

/** Several per-service reminders of the same kind merged into one notification. */
data class GroupedReminder(
    val kind: ReminderKind,
    val title: String,
    val text: String,
)

/** Global reminder preferences (app settings screen). */
data class ReminderSettings(
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val soundEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
)
