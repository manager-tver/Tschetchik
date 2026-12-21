package com.tohavpn.tschetchik.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class ConsumptionTest {

    private fun point(month: Int, value: Double) =
        ReadingPoint(meterId = 1, yearMonth = YearMonth.of(2026, month), value = value)

    private val points = listOf(
        point(9, 100.0),
        point(10, 112.0),
        point(11, 125.0),
        point(12, 130.0),
    )

    @Test
    fun `consumption of a month is the difference to the previous reading`() {
        assertEquals(12.0, Consumption.consumptionAt(points, YearMonth.of(2026, 10))!!, 1e-9)
        assertEquals(13.0, Consumption.consumptionAt(points, YearMonth.of(2026, 11))!!, 1e-9)
        assertEquals(5.0, Consumption.consumptionAt(points, YearMonth.of(2026, 12))!!, 1e-9)
    }

    @Test
    fun `consumption info compares with the previous month`() {
        val info = Consumption.infoAt(points, YearMonth.of(2026, 11))
        assertEquals(13.0, info.current!!, 1e-9)
        assertEquals(12.0, info.previous!!, 1e-9)
        assertEquals(1.0, info.delta!!, 1e-9)
    }

    @Test
    fun `last consumption info is what the home screen shows`() {
        val info = Consumption.lastConsumptionInfo(points)
        assertEquals(5.0, info.current!!, 1e-9)
        assertEquals(13.0, info.previous!!, 1e-9)
        assertEquals(-8.0, info.delta!!, 1e-9)
    }

    @Test
    fun `first ever reading has no consumption`() {
        assertNull(Consumption.consumptionAt(points, YearMonth.of(2026, 9)))
        val single = listOf(point(12, 42.0))
        val info = Consumption.lastConsumptionInfo(single)
        assertNull(info.current)
        assertNull(info.previous)
        assertNull(info.delta)
    }

    @Test
    fun `missing month and empty history return nulls`() {
        assertNull(Consumption.consumptionAt(points, YearMonth.of(2027, 1)))
        val info = Consumption.lastConsumptionInfo(emptyList())
        assertNull(info.current)
        assertNull(info.delta)
    }

    @Test
    fun `gap in history uses the previous recorded point`() {
        val gapped = listOf(point(9, 100.0), point(11, 130.0))
        assertEquals(30.0, Consumption.consumptionAt(gapped, YearMonth.of(2026, 11))!!, 1e-9)
    }

    @Test
    fun `previous and next points around a month`() {
        assertEquals(
            YearMonth.of(2026, 10),
            Consumption.previousPoint(points, YearMonth.of(2026, 11))?.yearMonth,
        )
        assertEquals(
            YearMonth.of(2026, 12),
            Consumption.nextPoint(points, YearMonth.of(2026, 11))?.yearMonth,
        )
        assertNull(Consumption.previousPoint(points, YearMonth.of(2026, 9)))
        assertNull(Consumption.nextPoint(points, YearMonth.of(2026, 12)))
    }
}
