@file:OptIn(ExperimentalCoroutinesApi::class)

package com.burhan.app.ui.prayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.burhan.app.data.location.DeviceLocationClient
import com.burhan.app.data.prayer.PrayerRepository
import com.burhan.app.data.settings.PrayerPrefs
import com.burhan.app.data.settings.UserSettingsRepository
import com.burhan.app.di.AppContainer
import com.burhan.app.domain.prayer.DayTimes
import com.burhan.app.domain.prayer.PrayerLocation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

sealed interface TimesUiState {
    data object Loading : TimesUiState
    data class Ready(val location: PrayerLocation, val today: DayTimes, val tomorrow: DayTimes) : TimesUiState
}

sealed interface CalendarUiState {
    data object Loading : CalendarUiState
    data class Ready(val month: YearMonth, val days: List<DayTimes>) : CalendarUiState
}

enum class LocationStatus { Idle, Locating, Denied, Unavailable }

/** One instance per signed-in account, shared by the Home, Prayer and Calendar screens. */
class PrayerViewModel(
    private val repo: PrayerRepository,
    private val settings: UserSettingsRepository,
    private val locationClient: DeviceLocationClient,
    private val refreshWidgets: suspend () -> Unit,
) : ViewModel() {

    val prefs: StateFlow<PrayerPrefs?> = settings.prayerPrefs
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null until the saved settings are loaded (so a wrong default is never shown for a split second). */
    val location: StateFlow<PrayerLocation?> = settings.prayerPrefs
        .map { it.toLocation() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val dateTicker: Flow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now())
            delay(30_000)
        }
    }.distinctUntilChanged()

    /** Today + tomorrow for the current place. Reloads on location change and when the date rolls over. */
    val times: StateFlow<TimesUiState> = combine(location.filterNotNull(), dateTicker) { loc, date -> loc to date }
        .flatMapLatest { (loc, date) ->
            flow<TimesUiState> {
                val today = repo.getDay(date, loc)
                val tomorrow = repo.getDay(date.plusDays(1), loc)
                emit(TimesUiState.Ready(loc, today, tomorrow))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimesUiState.Loading)

    // ---- calendar ----
    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    val calendar: StateFlow<CalendarUiState> = combine(location.filterNotNull(), _month) { loc, month -> loc to month }
        .flatMapLatest { (loc, month) ->
            flow<CalendarUiState> {
                emit(CalendarUiState.Loading)
                emit(CalendarUiState.Ready(month, repo.getMonth(month, loc)))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState.Loading)

    fun previousMonth() = _month.update { it.minusMonths(1) }
    fun nextMonth() = _month.update { it.plusMonths(1) }
    fun currentMonth() {
        _month.value = YearMonth.now()
    }

    // ---- location control ----
    private val _locationStatus = MutableStateFlow(LocationStatus.Idle)
    val locationStatus: StateFlow<LocationStatus> = _locationStatus.asStateFlow()

    private var locateJob: Job? = null

    fun hasLocationPermission(): Boolean = locationClient.hasPermission()

    /** Result of the system permission dialog. Denied -> automatic location is switched off (6 أكتوبر/chosen city is used). */
    fun onPermissionResult(granted: Boolean) {
        viewModelScope.launch {
            settings.markPermissionAsked()
            if (granted) {
                settings.setAutoLocation(true)
                refreshDeviceLocation()
            } else {
                settings.setAutoLocation(false)
                _locationStatus.value = LocationStatus.Denied
                refreshWidgets()
            }
        }
    }

    /** Called when the app comes to the foreground. */
    fun onAppStart() {
        viewModelScope.launch {
            val current = settings.prayerPrefs.first()
            if (!current.autoLocation) return@launch
            if (locationClient.hasPermission()) {
                refreshDeviceLocation()
            } else if (current.permissionAsked) {
                // Permission was revoked from system settings after being granted.
                settings.setAutoLocation(false)
                _locationStatus.value = LocationStatus.Denied
                refreshWidgets()
            }
        }
    }

    fun refreshDeviceLocation() {
        if (locateJob?.isActive == true) return
        locateJob = viewModelScope.launch {
            _locationStatus.value = LocationStatus.Locating
            val point = locationClient.currentLocation()
            if (point != null) {
                settings.setAutoPoint(point.latitude, point.longitude)
                _locationStatus.value = LocationStatus.Idle
                refreshWidgets()
            } else {
                _locationStatus.value =
                    if (locationClient.hasPermission()) LocationStatus.Unavailable else LocationStatus.Denied
            }
        }
    }

    /** Switch from the settings screen (permission is already granted when this is called with true). */
    fun setAutoLocation(enabled: Boolean) {
        viewModelScope.launch {
            settings.setAutoLocation(enabled)
            if (enabled) {
                refreshDeviceLocation()
            } else {
                _locationStatus.value = LocationStatus.Idle
                refreshWidgets()
            }
        }
    }

    fun selectCity(cityId: String) {
        viewModelScope.launch {
            settings.setCity(cityId)
            refreshWidgets()
        }
    }
}

class PrayerViewModelFactory(
    private val container: AppContainer,
    private val userId: String,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(PrayerViewModel::class.java)) { "Unknown ViewModel: ${modelClass.name}" }
        return PrayerViewModel(
            repo = container.prayerRepository,
            settings = container.settingsFor(userId),
            locationClient = container.deviceLocation,
            refreshWidgets = container::refreshWidgets,
        ) as T
    }
}
