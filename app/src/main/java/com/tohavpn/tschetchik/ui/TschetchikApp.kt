package com.tohavpn.tschetchik.ui
import com.tohavpn.tschetchik.domain.Month

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
private sealed interface Screen {
    data object Home : Screen
    data object AddService : Screen
    data object AppSettings : Screen
    data object About : Screen
    data class Detail(val serviceId: Long) : Screen
    data class ServiceSettings(val serviceId: Long) : Screen
}

private fun isNotificationPermissionGranted(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < 33) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
}

@Composable
fun TschetschikApp() {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val appViewModel: AppViewModel = viewModel(factory = AppViewModel.factory(application))

    val servicesWithMeters by appViewModel.services.collectAsState()
    val readings by appViewModel.readings.collectAsState()
    val payments by appViewModel.payments.collectAsState()
    val settings by appViewModel.settings.collectAsState()

    // Recomputed on every recomposition, so returning from system settings is picked up.
    val notificationsGranted = isNotificationPermissionGranted(context)

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) appViewModel.onNotificationPermissionGranted()
    }
    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= 33) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var aboutReturn by remember { mutableStateOf<Screen>(Screen.Home) }

    fun openAbout(from: Screen) {
        aboutReturn = from
        screen = Screen.About
    }

    BackHandler(enabled = screen != Screen.Home) {
        screen = when (val current = screen) {
            is Screen.ServiceSettings -> Screen.Detail(current.serviceId)
            is Screen.Detail -> Screen.Home
            is Screen.About -> aboutReturn
            else -> Screen.Home
        }
    }

    val serviceUis = remember(servicesWithMeters, readings) {
        servicesWithMeters.map { buildServiceUi(it, readings) }
    }

    when (val current = screen) {
        is Screen.Home -> HomeScreen(
            serviceUis = serviceUis,
            readings = readings,
            payments = payments,
            // Hide the banner when the master switch is off too: don't nag intentionally-off reminders.
            notificationsGranted = notificationsGranted || !settings.notificationsEnabled,
            onRequestNotifications = requestNotifications,
            onOpenService = { serviceId -> screen = Screen.Detail(serviceId) },
            onAddService = { screen = Screen.AddService },
            onOpenSettings = { screen = Screen.AppSettings },
            onOpenAbout = { openAbout(Screen.Home) },
            onTogglePaid = { serviceId, paid ->
                appViewModel.setPaid(serviceId, Month.current(), paid)
            },
        )

        is Screen.AddService -> AddServiceScreen(
            onBack = { screen = Screen.Home },
            onCreate = { name, unit, hasMeter, meterName ->
                appViewModel.addService(name, unit, hasMeter, meterName)
            },
            onCreated = { serviceId -> screen = Screen.ServiceSettings(serviceId) },
        )

        is Screen.Detail -> {
            val serviceUi = serviceUis.firstOrNull { it.service.id == current.serviceId }
            if (serviceUi == null) {
                ScreenScaffold(title = "Услуга", onBack = { screen = Screen.Home }) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(20.dp),
                    ) {
                        Text("Услуга не найдена. Возможно, она была удалена.")
                        Button(onClick = { screen = Screen.Home }) {
                            Text("На главный экран")
                        }
                    }
                }
            } else {
                ServiceDetailScreen(
                    serviceUi = serviceUi,
                    readings = readings,
                    payments = payments,
                    onBack = { screen = Screen.Home },
                    onOpenSettings = { screen = Screen.ServiceSettings(current.serviceId) },
                    onSaveReadings = { yearMonth, values, photo ->
                        appViewModel.saveReadings(yearMonth, values, photo)
                    },
                    onDeleteReadings = { meterIds, yearMonth ->
                        appViewModel.deleteReadings(meterIds, yearMonth)
                    },
                    onTogglePaid = { yearMonth, paid ->
                        appViewModel.setPaid(current.serviceId, yearMonth, paid)
                    },
                    onNewCameraPhoto = { appViewModel.newCameraPhoto() },
                    onCopyImage = { uri -> appViewModel.copyImageFromUri(uri) },
                )
            }
        }

        is Screen.ServiceSettings -> {
            val found = servicesWithMeters.firstOrNull { it.service.id == current.serviceId }
            if (found == null) {
                ScreenScaffold(title = "Настройки услуги", onBack = { screen = Screen.Home }) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(20.dp),
                    ) {
                        Text("Услуга не найдена. Возможно, она была удалена.")
                        Button(onClick = { screen = Screen.Home }) {
                            Text("На главный экран")
                        }
                    }
                }
            } else {
                ServiceSettingsScreen(
                    serviceWithMeters = found,
                    onBack = { screen = Screen.Detail(current.serviceId) },
                    onSave = { entity, renames ->
                        appViewModel.updateService(entity, renames)
                    },
                    onDeleteService = { serviceId -> appViewModel.deleteService(serviceId) },
                    onDeleted = { screen = Screen.Home },
                    onAddMeter = { serviceId, meterName ->
                        appViewModel.addMeter(serviceId, meterName)
                    },
                    onDeleteMeter = { meter -> appViewModel.deleteMeter(meter) },
                )
            }
        }

        is Screen.AppSettings -> AppSettingsScreen(
            settings = settings,
            notificationsGranted = notificationsGranted,
            onSettingsChanged = { newSettings -> appViewModel.updateSettings(newSettings) },
            onRequestNotifications = requestNotifications,
            onTestNotification = { onResult ->
                appViewModel.showTestNotification(settings.soundEnabled, onResult)
            },
            onOpenAbout = { openAbout(Screen.AppSettings) },
            onBack = { screen = Screen.Home },
        )

        is Screen.About -> AboutScreen(onBack = { screen = aboutReturn })
    }
}
