package com.tohavpn.tschetchik.domain

import java.util.Calendar

/**
 * Calendar month (year + month 1..12).
 *
 * Deliberately NOT the java.time class: desugared java.time needs timezone
 * data files that may be missing on some API 24-25 devices and crash the
 * app at cold start. java.util.Calendar is available on every Android.
 */
data class Month(val year: Int, val month: Int) : Comparable<Month> {
    init {
        require(month in 1..12) { "month must be 1..12, was $month" }
    }

    override fun compareTo(other: Month): Int =
        compareValuesBy(this, other, { it.year }, { it.month })

    fun lengthOfMonth(): Int = lengthOfMonth(year, month)

    override fun toString(): String = "%04d-%02d".format(year, month)

    companion object {
        fun parse(text: String): Month? {
            val parts = text.trim().split("-")
            if (parts.size != 2) return null
            val year = parts[0].toIntOrNull() ?: return null
            val month = parts[1].toIntOrNull() ?: return null
            if (month !in 1..12) return null
            return Month(year, month)
        }

        fun current(): Month = Day.today().month()

        fun lengthOfMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            else -> if (isLeapYear(year)) 29 else 28
        }

        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
    }
}

/** A concrete calendar day. Replaces the java.time date class (see [Month]). */
data class Day(val year: Int, val month: Int, val dayOfMonth: Int) : Comparable<Day> {
    init {
        require(month in 1..12) { "month must be 1..12, was $month" }
        require(dayOfMonth in 1..Month.lengthOfMonth(year, month)) {
            "dayOfMonth $dayOfMonth is out of range for $year-$month"
        }
    }

    fun month(): Month = Month(year, month)

    override fun compareTo(other: Day): Int =
        compareValuesBy(this, other, { it.year }, { it.month }, { it.dayOfMonth })

    override fun toString(): String = "%04d-%02d-%02d".format(year, month, dayOfMonth)

    companion object {
        fun today(): Day {
            val calendar = Calendar.getInstance()
            return Day(
                year = calendar.get(Calendar.YEAR),
                month = calendar.get(Calendar.MONTH) + 1,
                dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
            )
        }
    }
}
