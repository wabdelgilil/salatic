package com.salatic.app.data.calculator

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.salatic.app.data.model.ActivePrayerStatus
import com.salatic.app.data.model.CalculationMethodOption
import com.salatic.app.data.model.MadhabOption
import com.salatic.app.data.model.PrayerScheduleDay
import com.salatic.app.data.model.PrayerTimeItem
import com.salatic.app.data.model.PrayerType
import com.salatic.app.data.model.UserPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object PrayerTimeCalculator {

    fun calculateDay(
        date: LocalDate,
        prefs: UserPreferences
    ): PrayerScheduleDay {
        val coordinates = Coordinates(prefs.latitude, prefs.longitude)
        val dateComponents = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val params = buildParameters(prefs)

        val adhanTimes = PrayerTimes(coordinates, dateComponents, params)

        val rawMap = mapOf(
            PrayerType.FAJR to adhanTimes.fajr.toInstant(),
            PrayerType.SUNRISE to adhanTimes.sunrise.toInstant(),
            PrayerType.DHUHR to adhanTimes.dhuhr.toInstant(),
            PrayerType.ASR to adhanTimes.asr.toInstant(),
            PrayerType.MAGHRIB to adhanTimes.maghrib.toInstant(),
            PrayerType.ISHA to adhanTimes.isha.toInstant()
        )

        val items = PrayerType.entries.map { type ->
            val offsetMinutes = prefs.manualOffsetFor(type)
            val adhanInstant = rawMap.getValue(type)
                .truncatedTo(ChronoUnit.MINUTES)
                .plus(offsetMinutes.toLong(), ChronoUnit.MINUTES)

            val iqamaMins = prefs.iqamaMinutesFor(type)
            val iqamaInstant = if (prefs.iqamaEnabled && type.isObligatory && iqamaMins > 0) {
                adhanInstant.plus(iqamaMins.toLong(), ChronoUnit.MINUTES)
            } else {
                null
            }

            PrayerTimeItem(
                type = type,
                adhanTime = adhanInstant,
                iqamaTime = iqamaInstant,
                alertMode = prefs.alertModeFor(type),
                iqamaMinutes = iqamaMins
            )
        }

        return PrayerScheduleDay(date = date, items = items)
    }

    /**
     * Determines whether we are currently inside an Iqama countdown window,
     * or waiting for the next prayer's Adhan (today or tomorrow's Fajr).
     */
    fun getActiveStatus(
        now: Instant,
        today: PrayerScheduleDay,
        tomorrow: PrayerScheduleDay
    ): ActivePrayerStatus {
        // 1. Check if we are currently between an obligatory prayer's Adhan and its Iqama
        for (item in today.items) {
            val iqama = item.iqamaTime ?: continue
            if (!now.isBefore(item.adhanTime) && now.isBefore(iqama)) {
                return ActivePrayerStatus.IqamaCountdown(
                    prayer = item.type,
                    adhanTime = item.adhanTime,
                    iqamaTime = iqama
                )
            }
        }

        // 2. Otherwise find the next upcoming prayer today (skip Sunrise for "next prayer" only if desired?
        // Keeping all 6 or obligatory: usually users expect Sunrise or next obligatory; let's show next obligatory prayer
        // so after Fajr it shows Dhuhr, or show Sunrise if before Sunrise. Showing Sunrise before it passes is very helpful!)
        val nextToday = today.items.firstOrNull { it.adhanTime.isAfter(now) }
        if (nextToday != null) {
            return ActivePrayerStatus.NextAdhan(
                prayer = nextToday.type,
                targetTime = nextToday.adhanTime,
                isTomorrow = false
            )
        }

        // 3. After Isha -> tomorrow's Fajr
        val tomorrowFajr = tomorrow.items.first { it.type == PrayerType.FAJR }
        return ActivePrayerStatus.NextAdhan(
            prayer = PrayerType.FAJR,
            targetTime = tomorrowFajr.adhanTime,
            isTomorrow = true
        )
    }

    fun formatHijriDate(date: LocalDate, isArabic: Boolean): String {
        val hijri = HijrahDate.from(date)
        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        val formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", locale)
        return hijri.format(formatter)
    }

    fun formatGregorianDate(date: LocalDate, isArabic: Boolean): String {
        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        val formatter = DateTimeFormatter.ofPattern("EEEE، d MMMM yyyy".let {
            if (isArabic) it else "EEEE, d MMMM yyyy"
        }, locale)
        return date.format(formatter)
    }

    fun formatTime(instant: Instant, zoneId: ZoneId = ZoneId.systemDefault(), isArabic: Boolean): String {
        val locale = if (isArabic) Locale("ar") else Locale.ENGLISH
        val formatter = DateTimeFormatter.ofPattern("h:mm a", locale).withZone(zoneId)
        return formatter.format(instant)
    }

    private fun buildParameters(prefs: UserPreferences): CalculationParameters {
        val params = when (prefs.calculationMethod) {
            CalculationMethodOption.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA.parameters
            CalculationMethodOption.EGYPTIAN -> CalculationMethod.EGYPTIAN.parameters
            CalculationMethodOption.MWL -> CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            CalculationMethodOption.KARACHI -> CalculationMethod.KARACHI.parameters
            CalculationMethodOption.ISNA -> CalculationMethod.NORTH_AMERICA.parameters
            CalculationMethodOption.DUBAI -> CalculationMethod.DUBAI.parameters
            CalculationMethodOption.QATAR -> CalculationMethod.QATAR.parameters
            CalculationMethodOption.KUWAIT -> CalculationMethod.KUWAIT.parameters
            CalculationMethodOption.TURKEY -> CalculationParameters(18.0, 17.0)
        }
        params.madhab = when (prefs.madhab) {
            MadhabOption.SHAFI -> Madhab.SHAFI
            MadhabOption.HANAFI -> Madhab.HANAFI
        }
        return params
    }
}
