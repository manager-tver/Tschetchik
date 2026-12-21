package com.tohavpn.tschetchik.domain

import java.time.YearMonth

/**
 * Consumption = value of one month minus value of the previous recorded point.
 * Works for one meter's points sorted however they come.
 */
data class ConsumptionInfo(
    /** Consumption of [yearMonth] (null when there is no reading or no previous one). */
    val current: Double? = null,
    /** Consumption of the month before that (null when unavailable). */
    val previous: Double? = null,
) {
    /** current - previous, null when either part is missing. */
    val delta: Double? get() = if (current != null && previous != null) current - previous else null
}

object Consumption {

    fun sorted(points: List<ReadingPoint>): List<ReadingPoint> =
        points.sortedBy { it.yearMonth }

    fun pointAt(points: List<ReadingPoint>, yearMonth: YearMonth): ReadingPoint? =
        points.firstOrNull { it.yearMonth == yearMonth }

    /** Closest recorded point strictly before [month]. */
    fun previousPoint(points: List<ReadingPoint>, month: YearMonth): ReadingPoint? =
        points.filter { it.yearMonth < month }.maxByOrNull { it.yearMonth }

    /** Closest recorded point strictly after [month]. */
    fun nextPoint(points: List<ReadingPoint>, month: YearMonth): ReadingPoint? =
        points.filter { it.yearMonth > month }.minByOrNull { it.yearMonth }

    fun lastPoint(points: List<ReadingPoint>): ReadingPoint? =
        points.maxByOrNull { it.yearMonth }

    fun consumptionAt(points: List<ReadingPoint>, month: YearMonth): Double? {
        val current = pointAt(points, month) ?: return null
        val previous = previousPoint(points, month) ?: return null
        return current.value - previous.value
    }

    /** Consumption for [month] together with the consumption before it. */
    fun infoAt(points: List<ReadingPoint>, month: YearMonth): ConsumptionInfo {
        val current = consumptionAt(points, month)
        val previousPoint = previousPoint(points, month)
        val previous = previousPoint?.let { consumptionAt(points, it.yearMonth) }
        return ConsumptionInfo(current = current, previous = previous)
    }

    /** Consumption of the most recent recorded month (what the home screen shows). */
    fun lastConsumptionInfo(points: List<ReadingPoint>): ConsumptionInfo {
        val last = lastPoint(points) ?: return ConsumptionInfo()
        return infoAt(points, last.yearMonth)
    }
}
