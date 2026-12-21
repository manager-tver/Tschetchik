package com.tohavpn.tschetchik.domain

import java.time.LocalDate
import java.time.YearMonth

/**
 * Pure reminder-date logic.
 *
 * Every evening/morning a daily alarm wakes the app and asks this engine:
 * "what should be reminded today?" Rules (all configurable per service):
 *  - on the first recording day: "запишите показания" (skipped if already recorded);
 *  - on the last recording day (when the period is longer than one day):
 *    repeat if readings are still missing;
 *  - on the first payment day: "пора оплатить" (skipped if already paid);
 *  - on the last payment day: repeat if still not paid.
 *
 * Days larger than the month length (e.g. the 30th in February) are clamped
 * to the last day of the month.
 */
object ReminderEngine {

    fun clampedDay(day: Int, yearMonth: YearMonth): Int =
        day.coerceIn(1, 31).coerceAtMost(yearMonth.lengthOfMonth())

    fun remindersForDate(
        date: LocalDate,
        services: List<ServiceSchedule>,
        notificationsEnabled: Boolean,
        statusFor: (serviceId: Long, yearMonth: YearMonth) -> MonthStatus,
    ): List<Reminder> {
        if (!notificationsEnabled) return emptyList()

        val yearMonth = YearMonth.from(date)
        val day = date.dayOfMonth
        val result = mutableListOf<Reminder>()

        for (service in services) {
            if (!service.enabled) continue
            val status = statusFor(service.id, yearMonth)

            if (service.hasMeter && service.recordReminderEnabled && !status.recorded) {
                val startDay = clampedDay(service.recordStartDay, yearMonth)
                val endDay = clampedDay(maxOf(service.recordEndDay, service.recordStartDay), yearMonth)
                when {
                    day == startDay -> result += Reminder(
                        serviceId = service.id,
                        serviceName = service.name,
                        kind = ReminderKind.RECORD,
                        date = date,
                        message = "Запишите показания: ${service.name}.",
                    )
                    day == endDay && endDay != startDay -> result += Reminder(
                        serviceId = service.id,
                        serviceName = service.name,
                        kind = ReminderKind.RECORD_REPEAT,
                        date = date,
                        message = "Сегодня последний день записи показаний: ${service.name}. " +
                            "Показания ещё не записаны.",
                    )
                }
            }

            if (service.payReminderEnabled && !status.paid) {
                val startDay = clampedDay(service.payStartDay, yearMonth)
                val endDay = clampedDay(maxOf(service.payEndDay, service.payStartDay), yearMonth)
                val period = Formatters.periodLabel(service.payStartDay, service.payEndDay)
                when {
                    day == startDay && day == endDay -> result += Reminder(
                        serviceId = service.id,
                        serviceName = service.name,
                        kind = ReminderKind.PAY_START,
                        date = date,
                        message = "Пора оплатить: ${service.name}. Сегодня последний день оплаты.",
                    )
                    day == startDay -> result += Reminder(
                        serviceId = service.id,
                        serviceName = service.name,
                        kind = ReminderKind.PAY_START,
                        date = date,
                        message = "Пора оплатить: ${service.name} (период оплаты: $period).",
                    )
                    day == endDay -> result += Reminder(
                        serviceId = service.id,
                        serviceName = service.name,
                        kind = ReminderKind.PAY_LAST_DAY,
                        date = date,
                        message = "Сегодня последний день периода оплаты: ${service.name}. " +
                            "Отметьте «оплачено», когда заплатите.",
                    )
                }
            }
        }
        return result
    }

    /** Merges per-service reminders of one kind into a single notification text. */
    fun grouped(reminders: List<Reminder>): List<GroupedReminder> =
        reminders.groupBy { it.kind }.map { (kind, items) ->
            val title = when (kind) {
                ReminderKind.RECORD -> "Запишите показания"
                ReminderKind.RECORD_REPEAT -> "Показания ещё не записаны"
                ReminderKind.PAY_START -> "Пора оплатить"
                ReminderKind.PAY_LAST_DAY -> "Последний день оплаты"
            }
            val text = if (items.size == 1) {
                items.first().message
            } else {
                val names = items.joinToString(", ") { it.serviceName }
                when (kind) {
                    ReminderKind.RECORD -> "Запишите показания: $names."
                    ReminderKind.RECORD_REPEAT -> "Показания ещё не записаны: $names."
                    ReminderKind.PAY_START -> "Пора оплатить: $names."
                    ReminderKind.PAY_LAST_DAY -> "Сегодня последний день оплаты: $names."
                }
            }
            GroupedReminder(kind = kind, title = title, text = text)
        }
}
