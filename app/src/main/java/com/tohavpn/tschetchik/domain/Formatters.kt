package com.tohavpn.tschetchik.domain

import java.text.NumberFormat
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs

/** Russian month names, index 0 = January. */
private val MONTHS_NOMINATIVE = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
)

private val MONTHS_GENITIVE = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)

object Formatters {
    private val ruLocale = Locale("ru", "RU")

    fun monthNameNominative(yearMonth: YearMonth): String =
        MONTHS_NOMINATIVE[yearMonth.monthValue - 1]

    fun monthNameGenitive(yearMonth: YearMonth): String =
        MONTHS_GENITIVE[yearMonth.monthValue - 1]

    /** "Декабрь 2026" */
    fun monthYearLabel(yearMonth: YearMonth): String =
        "${monthNameNominative(yearMonth)} ${yearMonth.year}"

    /** "за декабрь" */
    fun monthPrepositional(yearMonth: YearMonth): String =
        "за ${monthNameGenitive(yearMonth)}"

    /** 30 -> "30-го числа" (works for every day 1..31). */
    fun dayOfMonthLabel(day: Int): String = "$day-го числа"

    /** 12..15 -> "с 12 по 15 число"; a single day -> "12-го числа". */
    fun periodLabel(startDay: Int, endDay: Int): String =
        if (startDay == endDay) dayOfMonthLabel(startDay)
        else "с $startDay по $endDay число"

    private fun numberFormat(): NumberFormat =
        NumberFormat.getNumberInstance(ruLocale).apply {
            isGroupingUsed = true
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }

    /** 1234.5 -> "1 234,5", 12.0 -> "12" */
    fun formatValue(value: Double): String = numberFormat().format(value)

    /** Value with unit, e.g. "12 м³". Empty unit is simply omitted. */
    fun formatWithUnit(value: Double, unit: String): String {
        val number = formatValue(value)
        return if (unit.isBlank()) number else "$number $unit"
    }

    /** Plain value for a text field: "1234,5" (no grouping spaces). */
    fun formatInput(value: Double): String {
        val plain = if (value == value.toLong().toDouble() && abs(value) < 1e15) {
            value.toLong().toString()
        } else {
            value.toString().replace('.', ',')
        }
        return plain
    }

    /**
     * Parses user input accepting both "1234,5" and "1234.5",
     * surrounding spaces and non-breaking spaces.
     */
    fun parseReading(text: String): Double? {
        val cleaned = text
            .replace("\u00A0", "")
            .replace("\u202F", "")
            .replace(" ", "")
            .replace(',', '.')
            .trim()
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()
    }

    /**
     * "на 2 м³ больше", "на 1,5 кВт·ч меньше", "как в прошлом месяце".
     * [delta] = this consumption minus previous consumption.
     */
    fun deltaDescription(delta: Double, unit: String): String = when {
        delta > 0 -> "на ${formatWithUnit(delta, unit)} больше, чем в прошлом месяце"
        delta < 0 -> "на ${formatWithUnit(abs(delta), unit)} меньше, чем в прошлом месяце"
        else -> "как в прошлом месяце"
    }

    fun timeLabel(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)
}
