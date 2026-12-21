package com.tohavpn.tschetchik.ui

import com.tohavpn.tschetchik.data.MeterEntity
import com.tohavpn.tschetchik.data.PaymentEntity
import com.tohavpn.tschetchik.data.ReadingEntity
import com.tohavpn.tschetchik.data.ServiceWithMeters
import com.tohavpn.tschetchik.domain.Consumption
import com.tohavpn.tschetchik.domain.ConsumptionInfo
import com.tohavpn.tschetchik.domain.ReadingPoint
import java.time.YearMonth

fun parseYearMonthOrNull(text: String): YearMonth? =
    runCatching { YearMonth.parse(text) }.getOrNull()

fun pointsForMeter(meterId: Long, readings: List<ReadingEntity>): List<ReadingPoint> =
    readings.filter { it.meterId == meterId }
        .mapNotNull { reading ->
            val ym = parseYearMonthOrNull(reading.yearMonth) ?: return@mapNotNull null
            ReadingPoint(meterId = meterId, yearMonth = ym, value = reading.value)
        }
        .sortedBy { it.yearMonth }

data class MeterUi(
    val meter: MeterEntity,
    val points: List<ReadingPoint>,
    val lastPoint: ReadingPoint?,
    val lastConsumption: ConsumptionInfo,
)

data class ServiceUi(
    val serviceWithMeters: ServiceWithMeters,
    val meterUis: List<MeterUi>,
) {
    val service get() = serviceWithMeters.service
    val meters get() = serviceWithMeters.meters

    fun readingFor(meterId: Long, month: YearMonth, readings: List<ReadingEntity>): ReadingEntity? =
        readings.firstOrNull { it.meterId == meterId && it.yearMonth == month.toString() }

    fun isRecorded(month: YearMonth, readings: List<ReadingEntity>): Boolean =
        service.hasMeter && meters.isNotEmpty() &&
            meters.all { meter -> readingFor(meter.id, month, readings) != null }

    fun isPaid(month: YearMonth, payments: List<PaymentEntity>): Boolean =
        payments.any { it.serviceId == service.id && it.yearMonth == month.toString() && it.paid }
}

fun buildServiceUi(
    serviceWithMeters: ServiceWithMeters,
    readings: List<ReadingEntity>,
): ServiceUi {
    val meterUis = serviceWithMeters.meters.map { meter ->
        val points = pointsForMeter(meter.id, readings)
        MeterUi(
            meter = meter,
            points = points,
            lastPoint = Consumption.lastPoint(points),
            lastConsumption = Consumption.lastConsumptionInfo(points),
        )
    }
    return ServiceUi(serviceWithMeters = serviceWithMeters, meterUis = meterUis)
}

data class MonthHistoryUi(
    val yearMonth: YearMonth,
    /** meterId -> reading of that month */
    val valuesByMeter: Map<Long, ReadingEntity>,
    /** meterId -> consumption (null when there is no previous reading) */
    val consumptionByMeter: Map<Long, Double?>,
    val paid: Boolean,
) {
    val photoPath: String? get() = valuesByMeter.values.firstNotNullOfOrNull { it.photoPath }
}

fun buildHistory(
    serviceUi: ServiceUi,
    readings: List<ReadingEntity>,
    payments: List<PaymentEntity>,
): List<MonthHistoryUi> {
    val months = mutableSetOf<YearMonth>()
    readings.filter { reading ->
        serviceUi.meters.any { it.id == reading.meterId }
    }.forEach { reading ->
        parseYearMonthOrNull(reading.yearMonth)?.let(months::add)
    }
    payments.filter { it.serviceId == serviceUi.service.id }.forEach { payment ->
        parseYearMonthOrNull(payment.yearMonth)?.let(months::add)
    }

    return months.sortedDescending().map { month ->
        val values = serviceUi.meters.mapNotNull { meter ->
            serviceUi.readingFor(meter.id, month, readings)?.let { meter.id to it }
        }.toMap()
        val consumptions = serviceUi.meterUis.associate { meterUi ->
            meterUi.meter.id to Consumption.consumptionAt(meterUi.points, month)
        }
        MonthHistoryUi(
            yearMonth = month,
            valuesByMeter = values,
            consumptionByMeter = consumptions,
            paid = serviceUi.isPaid(month, payments),
        )
    }
}
