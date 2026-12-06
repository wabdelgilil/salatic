package com.salatic.app.ui

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.salatic.app.data.calculator.PrayerTimeCalculator
import com.salatic.app.data.local.LocationHelper
import com.salatic.app.data.local.SettingsDataStore
import com.salatic.app.data.model.ActivePrayerStatus
import com.salatic.app.data.model.AdhanSoundOption
import com.salatic.app.data.model.AlertMode
import com.salatic.app.data.model.CalculationMethodOption
import com.salatic.app.data.model.City
import com.salatic.app.data.model.LanguageOption
import com.salatic.app.data.model.MadhabOption
import com.salatic.app.data.model.PrayerScheduleDay
import com.salatic.app.data.model.PrayerType
import com.salatic.app.data.model.ThemeOption
import com.salatic.app.data.model.UserPreferences
import com.salatic.app.service.AdhanPlaybackService
import com.salatic.app.service.PlaybackState
import com.salatic.app.service.PrayerAlarmScheduler
import com.salatic.app.service.PrayerKeepAliveService
import com.salatic.app.widget.PrayerWidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class HomeUiState(
    val preferences: UserPreferences = UserPreferences(),
    val today: PrayerScheduleDay? = null,
    val activeStatus: ActivePrayerStatus? = null,
    val countdownText: String = "00:00:00",
    val currentDate: LocalDate = LocalDate.now(),
    val isDetectingLocation: Boolean = false,
    val locationFeedback: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val dataStore = SettingsDataStore(appContext)
    private val locationHelper = LocationHelper(appContext)

    private val _now = MutableStateFlow(Instant.now())
    private val _isDetectingLocation = MutableStateFlow(false)
    private val _locationFeedback = MutableStateFlow<String?>(null)

    private var lastSilentLocationCheckMs: Long = 0L

    val playbackState: StateFlow<PlaybackState> = AdhanPlaybackService.playbackState

    val uiState: StateFlow<HomeUiState> = combine(
        dataStore.preferencesFlow,
        _now,
        _isDetectingLocation,
        _locationFeedback
    ) { prefs, now, detecting, feedback ->
        val zone = ZoneId.systemDefault()
        val todayDate = LocalDate.now(zone)
        val today = PrayerTimeCalculator.calculateDay(todayDate, prefs)
        val tomorrow = PrayerTimeCalculator.calculateDay(todayDate.plusDays(1), prefs)
        val status = PrayerTimeCalculator.getActiveStatus(now, today, tomorrow)

        val targetInstant = when (status) {
            is ActivePrayerStatus.IqamaCountdown -> status.iqamaTime
            is ActivePrayerStatus.NextAdhan -> status.targetTime
        }
        val remainingSeconds = Duration.between(now, targetInstant).seconds.coerceAtLeast(0L)
        val hours = remainingSeconds / 3600
        val minutes = (remainingSeconds % 3600) / 60
        val seconds = remainingSeconds % 60
        val countdown = if (status is ActivePrayerStatus.IqamaCountdown && hours == 0L) {
            String.format("%02d:%02d", minutes, seconds)
        } else {
            String.format("%02d:%02d:%02d", hours, minutes, seconds)
        }

        HomeUiState(
            preferences = prefs,
            today = today,
            activeStatus = status,
            countdownText = countdown,
            currentDate = todayDate,
            isDetectingLocation = detecting,
            locationFeedback = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        // 1-second live countdown ticker
        viewModelScope.launch {
            while (isActive) {
                _now.value = Instant.now()
                delay(1_000L)
            }
        }

        // Schedule alarms on startup, start permanent background status service, and check location
        viewModelScope.launch {
            val prefs = dataStore.getPreferences()
            PrayerAlarmScheduler.scheduleAll(appContext, prefs)
            PrayerKeepAliveService.startOrRefresh(appContext)
            PrayerWidgetUpdater.updateAll(appContext)
            if (!prefs.hasSetLocation) {
                detectLocation(silent = true)
            }
        }
    }

    /**
     * Called when app returns to foreground: if more than 30 minutes passed since last check,
     * silently confirms location via Network/IP and only updates if user moved > 15 km.
     */
    fun onAppResumed() {
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastSilentLocationCheckMs >= 30 * 60 * 1000L) {
            detectLocation(silent = true)
        }
    }

    fun clearLocationFeedback() {
        _locationFeedback.value = null
    }

    fun detectLocation(silent: Boolean = false) {
        if (_isDetectingLocation.value) return
        viewModelScope.launch {
            lastSilentLocationCheckMs = System.currentTimeMillis()
            if (!silent) _isDetectingLocation.value = true
            try {
                val detected = locationHelper.detectLocation()
                if (detected != null) {
                    val current = dataStore.getPreferences()
                    val movedKm = distanceKm(
                        current.latitude, current.longitude,
                        detected.latitude, detected.longitude
                    )
                    if (!silent || !current.hasSetLocation || movedKm > 15.0) {
                        dataStore.setDetectedLocation(
                            cityNameAr = detected.cityNameAr,
                            cityNameEn = detected.cityNameEn,
                            latitude = detected.latitude,
                            longitude = detected.longitude,
                            method = detected.method
                        )
                        rescheduleAndRefresh()
                    }
                    if (!silent) {
                        val isArabic = appContext.resources.configuration.locales[0].language == "ar"
                        _locationFeedback.value = if (isArabic) detected.cityNameAr else detected.cityNameEn
                    }
                } else if (!silent) {
                    _locationFeedback.value = "__FAILED__"
                }
            } finally {
                if (!silent) _isDetectingLocation.value = false
            }
        }
    }

    fun selectCity(city: City) {
        viewModelScope.launch {
            dataStore.setCity(city)
            rescheduleAndRefresh()
        }
    }

    fun cycleAlertMode(prayer: PrayerType) {
        viewModelScope.launch {
            val current = dataStore.getPreferences().alertModeFor(prayer)
            dataStore.setAlertMode(prayer, current.next())
            rescheduleAndRefresh()
        }
    }

    fun setCalculationMethod(method: CalculationMethodOption) {
        viewModelScope.launch {
            dataStore.setCalculationMethod(method)
            rescheduleAndRefresh()
        }
    }

    fun setMadhab(madhab: MadhabOption) {
        viewModelScope.launch {
            dataStore.setMadhab(madhab)
            rescheduleAndRefresh()
        }
    }

    fun setAdhanSound(sound: AdhanSoundOption) {
        viewModelScope.launch {
            dataStore.setAdhanSound(sound)
        }
    }

    fun setIqamaEnabled(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.setIqamaEnabled(enabled)
            rescheduleAndRefresh()
        }
    }

    fun setIqamaMinutes(prayer: PrayerType, minutes: Int) {
        viewModelScope.launch {
            dataStore.setIqamaMinutes(prayer, minutes)
            rescheduleAndRefresh()
        }
    }

    fun setManualOffset(prayer: PrayerType, offsetMinutes: Int) {
        viewModelScope.launch {
            dataStore.setManualOffset(prayer, offsetMinutes)
            rescheduleAndRefresh()
        }
    }

    fun setFlipToSilence(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.setFlipToSilence(enabled)
        }
    }

    fun setVibrateOnFlip(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.setVibrateOnFlip(enabled)
        }
    }

    fun setTheme(theme: ThemeOption) {
        viewModelScope.launch {
            dataStore.setTheme(theme)
        }
    }

    fun setLanguage(language: LanguageOption) {
        viewModelScope.launch {
            dataStore.setLanguage(language)
            val locales = when (language) {
                LanguageOption.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
                LanguageOption.AR -> LocaleListCompat.forLanguageTags("ar")
                LanguageOption.EN -> LocaleListCompat.forLanguageTags("en")
            }
            AppCompatDelegate.setApplicationLocales(locales)
            PrayerWidgetUpdater.updateAll(appContext)
        }
    }

    fun previewAdhan() {
        AdhanPlaybackService.startAudio(appContext, PrayerType.FAJR, isIqama = false, isTest = false)
    }

    fun previewIqama() {
        AdhanPlaybackService.startAudio(appContext, PrayerType.FAJR, isIqama = true, isTest = false)
    }

    fun startFlipTest() {
        AdhanPlaybackService.resetState()
        AdhanPlaybackService.startAudio(appContext, PrayerType.FAJR, isIqama = false, isTest = true)
    }

    fun stopAudio() {
        AdhanPlaybackService.stopAudio(appContext)
    }

    private suspend fun rescheduleAndRefresh() {
        val prefs = dataStore.getPreferences()
        PrayerAlarmScheduler.scheduleAll(appContext, prefs)
        PrayerKeepAliveService.startOrRefresh(appContext)
        PrayerWidgetUpdater.updateAll(appContext)
    }

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}
