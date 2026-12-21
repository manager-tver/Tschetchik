package com.tohavpn.tschetchik.ui
import com.tohavpn.tschetchik.domain.Month

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tohavpn.tschetchik.data.AppRepository
import com.tohavpn.tschetchik.data.MeterEntity
import com.tohavpn.tschetchik.data.PaymentEntity
import com.tohavpn.tschetchik.data.ReadingEntity
import com.tohavpn.tschetchik.data.ServiceEntity
import com.tohavpn.tschetchik.data.ServiceWithMeters
import com.tohavpn.tschetchik.domain.ReminderSettings
import com.tohavpn.tschetchik.reminders.AlarmScheduler
import com.tohavpn.tschetchik.reminders.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)

    val services: StateFlow<List<ServiceWithMeters>> = repository.observeServices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val readings: StateFlow<List<ReadingEntity>> = repository.observeReadings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val payments: StateFlow<List<PaymentEntity>> = repository.observePayments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<ReminderSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReminderSettings())

    init {
        viewModelScope.launch {
            // Startup must never crash the home screen: seeding and alarm
            // scheduling are best-effort and retried on the next launch.
            runCatching { repository.ensureSeeded() }
            runCatching { AlarmScheduler.reschedule(getApplication()) }
        }
    }

    fun saveReadings(yearMonth: Month, valuesByMeterId: Map<Long, Double>, photoPath: String?) {
        viewModelScope.launch { repository.saveReadings(yearMonth, valuesByMeterId, photoPath) }
    }

    fun deleteReadings(meterIds: List<Long>, yearMonth: Month) {
        viewModelScope.launch { repository.deleteReadingsForMonth(meterIds, yearMonth) }
    }

    fun setPaid(serviceId: Long, yearMonth: Month, paid: Boolean) {
        viewModelScope.launch { repository.setPaid(serviceId, yearMonth, paid) }
    }

    /** Persists a fully edited service (settings screen) and re-arms reminders. */
    fun updateService(service: ServiceEntity, meterRenames: Map<Long, String>) {
        viewModelScope.launch {
            repository.updateService(service)
            meterRenames.forEach { (meterId, newName) ->
                val meter = services.value
                    .flatMap { it.meters }
                    .firstOrNull { it.id == meterId }
                if (meter != null) repository.renameMeter(meter, newName)
            }
            AlarmScheduler.reschedule(getApplication())
        }
    }

    suspend fun addService(name: String, unit: String, hasMeter: Boolean, meterName: String): Long =
        repository.addService(name, unit, hasMeter, meterName)

    fun addMeter(serviceId: Long, name: String) {
        viewModelScope.launch { repository.addMeter(serviceId, name) }
    }

    fun deleteMeter(meter: MeterEntity) {
        viewModelScope.launch { repository.deleteMeter(meter.id) }
    }

    fun deleteService(serviceId: Long) {
        viewModelScope.launch {
            repository.deleteService(serviceId)
            AlarmScheduler.reschedule(getApplication())
        }
    }

    fun updateSettings(newSettings: ReminderSettings) {
        viewModelScope.launch {
            repository.settingsRepository.save(newSettings)
            NotificationHelper.ensureChannel(getApplication(), newSettings.soundEnabled)
            AlarmScheduler.reschedule(getApplication())
        }
    }

    /** Called after the notification permission was granted in system UI. */
    fun onNotificationPermissionGranted() {
        viewModelScope.launch { AlarmScheduler.reschedule(getApplication()) }
    }

    fun showTestNotification(soundEnabled: Boolean, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = NotificationHelper.showTest(getApplication(), soundEnabled)
            withContext(Dispatchers.Main) { onResult(ok) }
        }
    }

    fun newCameraPhoto(): Pair<Uri, String> = repository.newCameraPhoto()

    suspend fun copyImageFromUri(uri: Uri): String? =
        withContext(Dispatchers.IO) { repository.copyImageFromUri(uri) }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(AppViewModel::class.java)) {
                        "Unknown ViewModel class"
                    }
                    return AppViewModel(application) as T
                }
            }
    }
}
