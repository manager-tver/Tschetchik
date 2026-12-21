package com.tohavpn.tschetchik.domain

/** Template of a service created on first launch or by the "add service" screen. */
data class ServiceTemplate(
    val name: String,
    val unit: String,
    val hasMeter: Boolean,
    /** Names of meters; empty for payment-only services. */
    val meterNames: List<String>,
    val recordStartDay: Int = 25,
    val recordEndDay: Int = recordStartDay,
    val recordReminderEnabled: Boolean = hasMeter,
    val payStartDay: Int = 12,
    val payEndDay: Int = 15,
    val payReminderEnabled: Boolean = true,
)

/**
 * Default services. Everything is editable afterwards (rename, disable,
 * change days, add your own), e.g. gas is recorded on the 30th,
 * electricity on the 20th, payment period the 12th-15th.
 */
object SeedData {
    fun defaultServices(): List<ServiceTemplate> = listOf(
        ServiceTemplate(
            name = "Газ",
            unit = "м³",
            hasMeter = true,
            meterNames = listOf("Счётчик"),
            recordStartDay = 30,
            recordEndDay = 30,
            payStartDay = 12,
            payEndDay = 15,
        ),
        ServiceTemplate(
            name = "Вода",
            unit = "м³",
            hasMeter = true,
            meterNames = listOf("Холодная", "Горячая"),
            recordStartDay = 25,
            recordEndDay = 25,
            payStartDay = 12,
            payEndDay = 15,
        ),
        ServiceTemplate(
            name = "Свет",
            unit = "кВт·ч",
            hasMeter = true,
            meterNames = listOf("День", "Ночь"),
            recordStartDay = 20,
            recordEndDay = 20,
            payStartDay = 12,
            payEndDay = 15,
        ),
        ServiceTemplate(
            name = "Интернет",
            unit = "",
            hasMeter = false,
            meterNames = emptyList(),
            payStartDay = 1,
            payEndDay = 5,
        ),
        ServiceTemplate(
            name = "Телефон",
            unit = "",
            hasMeter = false,
            meterNames = emptyList(),
            payStartDay = 5,
            payEndDay = 10,
        ),
    )
}
