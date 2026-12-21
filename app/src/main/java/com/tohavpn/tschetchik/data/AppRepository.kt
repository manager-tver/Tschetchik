package com.tohavpn.tschetchik.data

import android.content.Context
import android.net.Uri
import com.tohavpn.tschetchik.domain.MonthStatus
import com.tohavpn.tschetchik.domain.SeedData
import com.tohavpn.tschetchik.domain.ServiceTemplate
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** Snapshot used by the reminder receiver: schedules + per-month statuses. */
data class ReminderSnapshot(
    val schedules: List<com.tohavpn.tschetchik.domain.ServiceSchedule>,
    private val statuses: Map<Pair<Long, YearMonth>, MonthStatus>,
) {
    fun statusFor(serviceId: Long, yearMonth: YearMonth): MonthStatus =
        statuses[serviceId to yearMonth] ?: MonthStatus.EMPTY
}

/**
 * Single entry point to local storage (Room + DataStore).
 * Everything stays on the device; there is no network code at all.
 */
class AppRepository(context: Context) {
    private val appContext: Context = context.applicationContext
    private val db: AppDatabase = AppDatabase.getInstance(appContext)
    private val serviceDao = db.serviceDao()
    private val meterDao = db.meterDao()
    private val readingDao = db.readingDao()
    private val paymentDao = db.paymentDao()

    val settingsRepository = SettingsRepository(appContext)
    val settingsFlow: Flow<com.tohavpn.tschetchik.domain.ReminderSettings> =
        settingsRepository.settingsFlow

    fun observeServices(): Flow<List<ServiceWithMeters>> = serviceDao.observeWithMeters()
    fun observeReadings(): Flow<List<ReadingEntity>> = readingDao.observeAll()
    fun observePayments(): Flow<List<PaymentEntity>> = paymentDao.observeAll()

    suspend fun ensureSeeded() {
        if (serviceDao.count() > 0) return
        SeedData.defaultServices().forEachIndexed { index, template ->
            insertTemplate(template, sortOrder = index)
        }
    }

    private suspend fun insertTemplate(template: ServiceTemplate, sortOrder: Int): Long {
        val serviceId = serviceDao.insert(
            ServiceEntity(
                name = template.name,
                unit = template.unit,
                hasMeter = template.hasMeter,
                enabled = true,
                sortOrder = sortOrder,
                recordStartDay = template.recordStartDay.coerceIn(1, 31),
                recordEndDay = template.recordEndDay.coerceIn(1, 31),
                recordReminderEnabled = template.recordReminderEnabled,
                payStartDay = template.payStartDay.coerceIn(1, 31),
                payEndDay = template.payEndDay.coerceIn(1, 31),
                payReminderEnabled = template.payReminderEnabled,
            ),
        )
        template.meterNames.forEachIndexed { meterIndex, meterName ->
            meterDao.insert(
                MeterEntity(serviceId = serviceId, name = meterName, sortOrder = meterIndex),
            )
        }
        return serviceId
    }

    suspend fun addService(
        name: String,
        unit: String,
        hasMeter: Boolean,
        meterName: String,
    ): Long {
        val template = ServiceTemplate(
            name = name.trim(),
            unit = if (hasMeter) unit else "",
            hasMeter = hasMeter,
            meterNames = if (hasMeter) listOf(meterName.trim().ifBlank { "Счётчик" }) else emptyList(),
            recordStartDay = 25,
            recordEndDay = 25,
            recordReminderEnabled = hasMeter,
            payStartDay = 12,
            payEndDay = 15,
            payReminderEnabled = true,
        )
        return insertTemplate(template, sortOrder = serviceDao.maxSortOrder() + 1)
    }

    suspend fun updateService(service: ServiceEntity) {
        val endDay = maxOf(service.recordEndDay, service.recordStartDay)
        val payEnd = maxOf(service.payEndDay, service.payStartDay)
        serviceDao.update(
            service.copy(
                recordStartDay = service.recordStartDay.coerceIn(1, 31),
                recordEndDay = endDay.coerceIn(1, 31),
                payStartDay = service.payStartDay.coerceIn(1, 31),
                payEndDay = payEnd.coerceIn(1, 31),
            ),
        )
    }

    suspend fun deleteService(serviceId: Long) = serviceDao.deleteById(serviceId)

    suspend fun addMeter(serviceId: Long, name: String) {
        val order = meterDao.countByService(serviceId)
        meterDao.insert(MeterEntity(serviceId = serviceId, name = name.trim(), sortOrder = order))
    }

    suspend fun renameMeter(meter: MeterEntity, newName: String) {
        if (newName.isNotBlank()) meterDao.update(meter.copy(name = newName.trim()))
    }

    suspend fun deleteMeter(meterId: Long) = meterDao.deleteById(meterId)

    /**
     * Saves one reading per given meter for [yearMonth].
     * [photoPath] null keeps the previously attached photo of that month, if any.
     */
    suspend fun saveReadings(
        yearMonth: YearMonth,
        valuesByMeterId: Map<Long, Double>,
        photoPath: String?,
    ) {
        val monthKey = yearMonth.toString()
        val today = LocalDate.now().toString()
        valuesByMeterId.forEach { (meterId, value) ->
            val existing = readingDao.getForMeterMonth(meterId, monthKey)
            readingDao.upsert(
                ReadingEntity(
                    id = existing?.id ?: 0,
                    meterId = meterId,
                    yearMonth = monthKey,
                    value = value,
                    photoPath = photoPath ?: existing?.photoPath,
                    enteredDate = today,
                ),
            )
        }
    }

    suspend fun deleteReadingsForMonth(meterIds: List<Long>, yearMonth: YearMonth) {
        if (meterIds.isNotEmpty()) readingDao.deleteForMonth(meterIds, yearMonth.toString())
    }

    suspend fun setPaid(serviceId: Long, yearMonth: YearMonth, paid: Boolean) {
        paymentDao.upsert(
            PaymentEntity(
                serviceId = serviceId,
                yearMonth = yearMonth.toString(),
                paid = paid,
                paidDate = if (paid) LocalDate.now().toString() else null,
            ),
        )
    }

    /** Builds the data the reminder engine needs (used from the alarm receiver). */
    suspend fun reminderSnapshot(): ReminderSnapshot {
        val services = serviceDao.getAllWithMeters()
        val readings = readingDao.getAll()
        val payments = paymentDao.getAll()

        val readingsByMeterMonth = readings.groupBy { it.meterId to it.yearMonth }
        val paidByServiceMonth = payments
            .filter { it.paid }
            .associate { (it.serviceId to it.yearMonth) to true }

        val statuses = mutableMapOf<Pair<Long, YearMonth>, MonthStatus>()
        val allMonths = (readings.map { it.yearMonth } + payments.map { it.yearMonth })
            .mapNotNull { runCatching { YearMonth.parse(it) }.getOrNull() }
            .toSet() + YearMonth.now()

        for (serviceWithMeters in services) {
            val service = serviceWithMeters.service
            for (month in allMonths) {
                val monthKey = month.toString()
                val recorded = service.hasMeter && serviceWithMeters.meters.isNotEmpty() &&
                    serviceWithMeters.meters.all { meter ->
                        readingsByMeterMonth.containsKey(meter.id to monthKey)
                    }
                val paid = paidByServiceMonth.containsKey(service.id to monthKey)
                statuses[service.id to month] = MonthStatus(recorded = recorded, paid = paid)
            }
        }

        return ReminderSnapshot(
            schedules = services.map { it.service.toSchedule() },
            statuses = statuses,
        )
    }

    //region Photos (local files only)

    fun photosDir(): File = File(appContext.filesDir, "photos").apply { mkdirs() }

    /** New empty file + its FileProvider Uri for the camera. */
    fun newCameraPhoto(): Pair<Uri, String> {
        val file = File(photosDir(), "meter_${System.currentTimeMillis()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file,
        )
        return uri to file.absolutePath
    }

    /** Copies a gallery image into app-private storage, returns its path. */
    fun copyImageFromUri(uri: Uri): String? = runCatching {
        val file = File(photosDir(), "meter_${System.currentTimeMillis()}.jpg")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        file.absolutePath
    }.getOrNull()

    //endregion
}
