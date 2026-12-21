package com.tohavpn.tschetchik.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ReminderEngineTest {

    private fun service(
        id: Long = 1,
        name: String = "Газ",
        hasMeter: Boolean = true,
        enabled: Boolean = true,
        recordReminderEnabled: Boolean = true,
        recordStartDay: Int = 30,
        recordEndDay: Int = 30,
        payReminderEnabled: Boolean = true,
        payStartDay: Int = 12,
        payEndDay: Int = 15,
    ) = ServiceSchedule(
        id = id,
        name = name,
        hasMeter = hasMeter,
        enabled = enabled,
        recordReminderEnabled = recordReminderEnabled,
        recordStartDay = recordStartDay,
        recordEndDay = recordEndDay,
        payReminderEnabled = payReminderEnabled,
        payStartDay = payStartDay,
        payEndDay = payEndDay,
    )

    private fun reminders(
        date: LocalDate,
        services: List<ServiceSchedule>,
        statuses: Map<Pair<Long, YearMonth>, MonthStatus> = emptyMap(),
        notificationsEnabled: Boolean = true,
    ): List<Reminder> = ReminderEngine.remindersForDate(
        date = date,
        services = services,
        notificationsEnabled = notificationsEnabled,
    ) { serviceId, yearMonth -> statuses[serviceId to yearMonth] ?: MonthStatus.EMPTY }

    @Test
    fun `record reminder fires on the configured day like gas on the 30th`() {
        val result = reminders(LocalDate.of(2026, 12, 30), listOf(service()))
        assertEquals(1, result.size)
        assertEquals(ReminderKind.RECORD, result[0].kind)
        assertTrue(result[0].message.contains("Газ"))
    }

    @Test
    fun `no record reminder on other days`() {
        val result = reminders(LocalDate.of(2026, 12, 29), listOf(service()))
        assertTrue(result.isEmpty())
    }

    @Test
    fun `day 30 in February is clamped to the last day of the month`() {
        // 2027 is not a leap year: February has 28 days.
        val result = reminders(LocalDate.of(2027, 2, 28), listOf(service(recordStartDay = 30)))
        assertEquals(listOf(ReminderKind.RECORD), result.map { it.kind })

        val notYet = reminders(LocalDate.of(2027, 2, 27), listOf(service(recordStartDay = 30)))
        assertTrue(notYet.isEmpty())
    }

    @Test
    fun `day 30 in leap February fires on the 29th`() {
        val result = reminders(
            LocalDate.of(2028, 2, 29),
            listOf(service(recordStartDay = 30, recordEndDay = 30)),
        )
        assertEquals(listOf(ReminderKind.RECORD), result.map { it.kind })
    }

    @Test
    fun `record reminder is skipped when readings are already recorded`() {
        val date = LocalDate.of(2026, 12, 30)
        val statuses = mapOf((1L to YearMonth.of(2026, 12)) to MonthStatus(recorded = true))
        val result = reminders(date, listOf(service()), statuses)
        assertTrue(result.none { it.kind == ReminderKind.RECORD })
    }

    @Test
    fun `last day of recording period repeats when still not recorded`() {
        val svc = service(recordStartDay = 25, recordEndDay = 30)
        val last = reminders(LocalDate.of(2026, 12, 30), listOf(svc))
        assertEquals(listOf(ReminderKind.RECORD_REPEAT), last.map { it.kind })

        val statuses = mapOf((1L to YearMonth.of(2026, 12)) to MonthStatus(recorded = true))
        val recorded = reminders(LocalDate.of(2026, 12, 30), listOf(svc), statuses)
        assertTrue(recorded.isEmpty())
    }

    @Test
    fun `payment reminder fires at the start of the period`() {
        val result = reminders(LocalDate.of(2026, 12, 12), listOf(service()))
        assertEquals(listOf(ReminderKind.PAY_START), result.map { it.kind })
        assertTrue(result[0].message.contains("с 12 по 15 число"))
    }

    @Test
    fun `payment reminder repeats on the last day when not paid`() {
        val result = reminders(LocalDate.of(2026, 12, 15), listOf(service()))
        assertEquals(listOf(ReminderKind.PAY_LAST_DAY), result.map { it.kind })
    }

    @Test
    fun `no payment reminders when already paid`() {
        val statuses = mapOf((1L to YearMonth.of(2026, 12)) to MonthStatus(paid = true))
        assertTrue(reminders(LocalDate.of(2026, 12, 12), listOf(service()), statuses).isEmpty())
        assertTrue(reminders(LocalDate.of(2026, 12, 15), listOf(service()), statuses).isEmpty())
    }

    @Test
    fun `single-day payment period produces exactly one reminder`() {
        val svc = service(payStartDay = 10, payEndDay = 10)
        val result = reminders(LocalDate.of(2026, 12, 10), listOf(svc))
        assertEquals(listOf(ReminderKind.PAY_START), result.map { it.kind })
    }

    @Test
    fun `record toggles are independent per service and duty`() {
        val gas = service(id = 1, name = "Газ", recordReminderEnabled = false)
        val light = service(id = 2, name = "Свет", recordStartDay = 20, recordEndDay = 20, payReminderEnabled = false)

        // Gas recording reminder is off, its payment reminder stays on.
        val on30 = reminders(LocalDate.of(2026, 12, 30), listOf(gas, light))
        assertTrue(on30.none { it.serviceName == "Газ" && it.kind == ReminderKind.RECORD })

        val on12 = reminders(LocalDate.of(2026, 12, 12), listOf(gas, light))
        assertTrue(on12.any { it.serviceName == "Газ" && it.kind == ReminderKind.PAY_START })
        assertTrue(on12.none { it.serviceName == "Свет" })

        val on20 = reminders(LocalDate.of(2026, 12, 20), listOf(gas, light))
        assertEquals(listOf("Свет"), on20.filter { it.kind == ReminderKind.RECORD }.map { it.serviceName })
    }

    @Test
    fun `payment-only service never reminds about readings`() {
        val internet = service(
            id = 5,
            name = "Интернет",
            hasMeter = false,
            recordReminderEnabled = true,
            recordStartDay = 1,
            payStartDay = 1,
            payEndDay = 5,
        )
        val result = reminders(LocalDate.of(2026, 12, 1), listOf(internet))
        assertEquals(listOf(ReminderKind.PAY_START), result.map { it.kind })
    }

    @Test
    fun `disabled service and master switch produce no reminders`() {
        val svc = service(enabled = false)
        assertTrue(reminders(LocalDate.of(2026, 12, 30), listOf(svc)).isEmpty())

        val off = reminders(
            date = LocalDate.of(2026, 12, 30),
            services = listOf(service()),
            notificationsEnabled = false,
        )
        assertTrue(off.isEmpty())
    }

    @Test
    fun `grouped merges services of the same kind into one notification`() {
        val gas = service(id = 1, name = "Газ", recordStartDay = 30, recordEndDay = 30)
        val water = service(id = 2, name = "Вода", recordStartDay = 30, recordEndDay = 30)
        val all = reminders(LocalDate.of(2026, 12, 30), listOf(gas, water))

        val grouped = ReminderEngine.grouped(all)
        assertEquals(1, grouped.size)
        assertEquals("Запишите показания", grouped[0].title)
        assertTrue(grouped[0].text.contains("Газ"))
        assertTrue(grouped[0].text.contains("Вода"))
    }

    @Test
    fun `seeded defaults match the examples from the task`() {
        val defaults = SeedData.defaultServices()
        val byName = defaults.associateBy { it.name }

        assertEquals(30, byName.getValue("Газ").recordStartDay)
        assertEquals(20, byName.getValue("Свет").recordStartDay)
        assertEquals(listOf("Холодная", "Горячая"), byName.getValue("Вода").meterNames)
        assertEquals(listOf("День", "Ночь"), byName.getValue("Свет").meterNames)
        assertEquals(12, byName.getValue("Газ").payStartDay)
        assertEquals(15, byName.getValue("Газ").payEndDay)
        assertTrue(byName.getValue("Газ").hasMeter)
        assertEquals(false, byName.getValue("Интернет").hasMeter)
        assertEquals(false, byName.getValue("Телефон").hasMeter)
    }
}
