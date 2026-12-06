package com.salatic.app.data.model

import java.time.Instant
import java.time.LocalDate

enum class PrayerType(
    val key: String,
    val isObligatory: Boolean,
    val defaultIqamaMinutes: Int
) {
    FAJR("fajr", true, 20),
    SUNRISE("sunrise", false, 0),
    DHUHR("dhuhr", true, 15),
    ASR("asr", true, 15),
    MAGHRIB("maghrib", true, 10),
    ISHA("isha", true, 15);

    companion object {
        fun fromKey(key: String?): PrayerType? = entries.find { it.key == key }
        val obligatoryPrayers: List<PrayerType> = entries.filter { it.isObligatory }
    }
}

enum class AlertMode(val key: String) {
    ADHAN("adhan"),
    TAKBIR("takbir"),
    SILENT("silent"),
    OFF("off");

    fun next(): AlertMode = when (this) {
        ADHAN -> TAKBIR
        TAKBIR -> SILENT
        SILENT -> OFF
        OFF -> ADHAN
    }

    companion object {
        fun fromKey(key: String?): AlertMode = entries.find { it.key == key } ?: ADHAN
    }
}

enum class CalculationMethodOption(val key: String) {
    UMM_AL_QURA("umm_al_qura"),
    EGYPTIAN("egyptian"),
    MWL("mwl"),
    KARACHI("karachi"),
    ISNA("isna"),
    DUBAI("dubai"),
    QATAR("qatar"),
    KUWAIT("kuwait"),
    TURKEY("turkey");

    companion object {
        fun fromKey(key: String?): CalculationMethodOption =
            entries.find { it.key == key } ?: UMM_AL_QURA
    }
}

enum class MadhabOption(val key: String) {
    SHAFI("shafi"),
    HANAFI("hanafi");

    companion object {
        fun fromKey(key: String?): MadhabOption =
            entries.find { it.key == key } ?: SHAFI
    }
}

enum class AdhanSoundOption(val key: String) {
    ADHAN_SOFT("adhan_soft"),
    TAKBIR_SHORT("takbir_short");

    companion object {
        fun fromKey(key: String?): AdhanSoundOption =
            entries.find { it.key == key } ?: ADHAN_SOFT
    }
}

enum class ThemeOption(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeOption =
            entries.find { it.key == key } ?: SYSTEM
    }
}

enum class LanguageOption(val key: String) {
    SYSTEM("system"),
    AR("ar"),
    EN("en");

    companion object {
        fun fromKey(key: String?): LanguageOption =
            entries.find { it.key == key } ?: SYSTEM
    }
}

data class City(
    val nameAr: String,
    val nameEn: String,
    val countryAr: String,
    val countryEn: String,
    val latitude: Double,
    val longitude: Double,
    val defaultMethod: CalculationMethodOption
) {
    fun displayName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
    fun displayFull(isArabic: Boolean): String =
        if (isArabic) "$nameAr، $countryAr" else "$nameEn, $countryEn"
}

data class UserPreferences(
    val cityNameAr: String = "القاهرة",
    val cityNameEn: String = "Cairo",
    val latitude: Double = 30.0444,
    val longitude: Double = 31.2357,
    val hasSetLocation: Boolean = false,
    val calculationMethod: CalculationMethodOption = CalculationMethodOption.EGYPTIAN,
    val madhab: MadhabOption = MadhabOption.SHAFI,
    val adhanSound: AdhanSoundOption = AdhanSoundOption.ADHAN_SOFT,
    val iqamaEnabled: Boolean = true,
    val flipToSilenceEnabled: Boolean = true,
    val vibrateOnFlip: Boolean = true,
    val theme: ThemeOption = ThemeOption.SYSTEM,
    val language: LanguageOption = LanguageOption.SYSTEM,
    val alertModes: Map<PrayerType, AlertMode> = defaultAlertModes(),
    val iqamaMinutes: Map<PrayerType, Int> = defaultIqamaMinutes(),
    val manualOffsets: Map<PrayerType, Int> = defaultManualOffsets()
) {
    fun alertModeFor(prayer: PrayerType): AlertMode =
        alertModes[prayer] ?: if (prayer.isObligatory) AlertMode.ADHAN else AlertMode.OFF

    fun iqamaMinutesFor(prayer: PrayerType): Int =
        if (!prayer.isObligatory) 0 else (iqamaMinutes[prayer] ?: prayer.defaultIqamaMinutes)

    fun manualOffsetFor(prayer: PrayerType): Int = manualOffsets[prayer] ?: 0

    fun displayCity(isArabic: Boolean): String =
        if (isArabic) cityNameAr.ifBlank { cityNameEn } else cityNameEn.ifBlank { cityNameAr }

    companion object {
        fun defaultAlertModes(): Map<PrayerType, AlertMode> = mapOf(
            PrayerType.FAJR to AlertMode.ADHAN,
            PrayerType.SUNRISE to AlertMode.OFF,
            PrayerType.DHUHR to AlertMode.ADHAN,
            PrayerType.ASR to AlertMode.ADHAN,
            PrayerType.MAGHRIB to AlertMode.ADHAN,
            PrayerType.ISHA to AlertMode.ADHAN
        )

        fun defaultIqamaMinutes(): Map<PrayerType, Int> = mapOf(
            PrayerType.FAJR to 20,
            PrayerType.SUNRISE to 0,
            PrayerType.DHUHR to 15,
            PrayerType.ASR to 15,
            PrayerType.MAGHRIB to 10,
            PrayerType.ISHA to 15
        )

        fun defaultManualOffsets(): Map<PrayerType, Int> =
            PrayerType.entries.associateWith { 0 }
    }
}

data class PrayerTimeItem(
    val type: PrayerType,
    val adhanTime: Instant,
    val iqamaTime: Instant?,
    val alertMode: AlertMode,
    val iqamaMinutes: Int
)

data class PrayerScheduleDay(
    val date: LocalDate,
    val items: List<PrayerTimeItem>
)

sealed class ActivePrayerStatus {
    data class NextAdhan(
        val prayer: PrayerType,
        val targetTime: Instant,
        val isTomorrow: Boolean
    ) : ActivePrayerStatus()

    data class IqamaCountdown(
        val prayer: PrayerType,
        val adhanTime: Instant,
        val iqamaTime: Instant
    ) : ActivePrayerStatus()
}
