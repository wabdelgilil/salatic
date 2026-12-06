package com.salatic.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.salatic.app.data.model.AdhanSoundOption
import com.salatic.app.data.model.AlertMode
import com.salatic.app.data.model.CalculationMethodOption
import com.salatic.app.data.model.City
import com.salatic.app.data.model.LanguageOption
import com.salatic.app.data.model.MadhabOption
import com.salatic.app.data.model.PrayerType
import com.salatic.app.data.model.ThemeOption
import com.salatic.app.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "salatic_prefs")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val CITY_AR = stringPreferencesKey("city_ar")
        val CITY_EN = stringPreferencesKey("city_en")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val HAS_SET_LOCATION = booleanPreferencesKey("has_set_location")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val MADHAB = stringPreferencesKey("madhab")
        val ADHAN_SOUND = stringPreferencesKey("adhan_sound")
        val IQAMA_ENABLED = booleanPreferencesKey("iqama_enabled")
        val FLIP_TO_SILENCE = booleanPreferencesKey("flip_to_silence")
        val VIBRATE_ON_FLIP = booleanPreferencesKey("vibrate_on_flip")
        val THEME = stringPreferencesKey("theme")
        val LANGUAGE = stringPreferencesKey("language")

        fun alertMode(prayer: PrayerType) = stringPreferencesKey("alert_${prayer.key}")
        fun iqamaMinutes(prayer: PrayerType) = intPreferencesKey("iqama_${prayer.key}")
        fun manualOffset(prayer: PrayerType) = intPreferencesKey("offset_${prayer.key}")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val alertModes = PrayerType.entries.associateWith { prayer ->
            val saved = prefs[Keys.alertMode(prayer)]
            if (saved != null) {
                AlertMode.fromKey(saved)
            } else {
                if (prayer.isObligatory) AlertMode.ADHAN else AlertMode.OFF
            }
        }
        val iqamaMinutes = PrayerType.entries.associateWith { prayer ->
            prefs[Keys.iqamaMinutes(prayer)] ?: prayer.defaultIqamaMinutes
        }
        val manualOffsets = PrayerType.entries.associateWith { prayer ->
            prefs[Keys.manualOffset(prayer)] ?: 0
        }

        UserPreferences(
            cityNameAr = prefs[Keys.CITY_AR] ?: "القاهرة",
            cityNameEn = prefs[Keys.CITY_EN] ?: "Cairo",
            latitude = prefs[Keys.LATITUDE] ?: 30.0444,
            longitude = prefs[Keys.LONGITUDE] ?: 31.2357,
            hasSetLocation = prefs[Keys.HAS_SET_LOCATION] ?: false,
            calculationMethod = CalculationMethodOption.fromKey(prefs[Keys.CALC_METHOD] ?: CalculationMethodOption.EGYPTIAN.key),
            madhab = MadhabOption.fromKey(prefs[Keys.MADHAB]),
            adhanSound = AdhanSoundOption.fromKey(prefs[Keys.ADHAN_SOUND]),
            iqamaEnabled = prefs[Keys.IQAMA_ENABLED] ?: true,
            flipToSilenceEnabled = prefs[Keys.FLIP_TO_SILENCE] ?: true,
            vibrateOnFlip = prefs[Keys.VIBRATE_ON_FLIP] ?: true,
            theme = ThemeOption.fromKey(prefs[Keys.THEME]),
            language = LanguageOption.fromKey(prefs[Keys.LANGUAGE]),
            alertModes = alertModes,
            iqamaMinutes = iqamaMinutes,
            manualOffsets = manualOffsets
        )
    }

    suspend fun getPreferences(): UserPreferences = preferencesFlow.first()

    suspend fun setCity(city: City) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CITY_AR] = city.nameAr
            prefs[Keys.CITY_EN] = city.nameEn
            prefs[Keys.LATITUDE] = city.latitude
            prefs[Keys.LONGITUDE] = city.longitude
            prefs[Keys.HAS_SET_LOCATION] = true
            prefs[Keys.CALC_METHOD] = city.defaultMethod.key
        }
    }

    suspend fun setDetectedLocation(
        cityNameAr: String,
        cityNameEn: String,
        latitude: Double,
        longitude: Double,
        method: CalculationMethodOption
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CITY_AR] = cityNameAr
            prefs[Keys.CITY_EN] = cityNameEn
            prefs[Keys.LATITUDE] = latitude
            prefs[Keys.LONGITUDE] = longitude
            prefs[Keys.HAS_SET_LOCATION] = true
            prefs[Keys.CALC_METHOD] = method.key
        }
    }

    suspend fun setCalculationMethod(method: CalculationMethodOption) {
        context.dataStore.edit { it[Keys.CALC_METHOD] = method.key }
    }

    suspend fun setMadhab(madhab: MadhabOption) {
        context.dataStore.edit { it[Keys.MADHAB] = madhab.key }
    }

    suspend fun setAdhanSound(sound: AdhanSoundOption) {
        context.dataStore.edit { it[Keys.ADHAN_SOUND] = sound.key }
    }

    suspend fun setAlertMode(prayer: PrayerType, mode: AlertMode) {
        context.dataStore.edit { it[Keys.alertMode(prayer)] = mode.key }
    }

    suspend fun setIqamaEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IQAMA_ENABLED] = enabled }
    }

    suspend fun setIqamaMinutes(prayer: PrayerType, minutes: Int) {
        context.dataStore.edit { it[Keys.iqamaMinutes(prayer)] = minutes.coerceIn(0, 60) }
    }

    suspend fun setManualOffset(prayer: PrayerType, offsetMinutes: Int) {
        context.dataStore.edit { it[Keys.manualOffset(prayer)] = offsetMinutes.coerceIn(-30, 30) }
    }

    suspend fun setFlipToSilence(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLIP_TO_SILENCE] = enabled }
    }

    suspend fun setVibrateOnFlip(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATE_ON_FLIP] = enabled }
    }

    suspend fun setTheme(theme: ThemeOption) {
        context.dataStore.edit { it[Keys.THEME] = theme.key }
    }

    suspend fun setLanguage(language: LanguageOption) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.key }
    }
}
