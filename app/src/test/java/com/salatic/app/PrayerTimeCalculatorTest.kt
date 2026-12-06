package com.salatic.app

import com.salatic.app.data.calculator.PrayerTimeCalculator
import com.salatic.app.data.local.CitiesRepository
import com.salatic.app.data.model.ActivePrayerStatus
import com.salatic.app.data.model.CalculationMethodOption
import com.salatic.app.data.model.PrayerType
import com.salatic.app.data.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class PrayerTimeCalculatorTest {

    @Test
    fun cairoPrayerTimesAreChronologicalAndIncludeIqama() {
        val prefs = UserPreferences(
            cityNameAr = "القاهرة",
            cityNameEn = "Cairo",
            latitude = 30.0444,
            longitude = 31.2357,
            calculationMethod = CalculationMethodOption.EGYPTIAN,
            iqamaEnabled = true
        )
        val date = LocalDate.of(2026, 6, 15)
        val day = PrayerTimeCalculator.calculateDay(date, prefs)

        assertEquals(6, day.items.size)
        for (i in 0 until day.items.size - 1) {
            assertTrue(
                "Expected ${day.items[i].type} before ${day.items[i + 1].type}",
                day.items[i].adhanTime.isBefore(day.items[i + 1].adhanTime)
            )
        }

        // Fajr has 20 min Iqama by default, Sunrise has no Iqama
        val fajr = day.items.first { it.type == PrayerType.FAJR }
        val sunrise = day.items.first { it.type == PrayerType.SUNRISE }
        assertNotNull(fajr.iqamaTime)
        assertEquals(20L, ChronoUnit.MINUTES.between(fajr.adhanTime, fajr.iqamaTime))
        assertNull(sunrise.iqamaTime)
    }

    @Test
    fun activeStatusSwitchesToIqamaCountdownBetweenAdhanAndIqama() {
        val prefs = UserPreferences(
            latitude = 21.4225,
            longitude = 39.8262,
            calculationMethod = CalculationMethodOption.UMM_AL_QURA,
            iqamaEnabled = true
        )
        val today = PrayerTimeCalculator.calculateDay(LocalDate.of(2026, 6, 15), prefs)
        val tomorrow = PrayerTimeCalculator.calculateDay(LocalDate.of(2026, 6, 16), prefs)

        val dhuhr = today.items.first { it.type == PrayerType.DHUHR }
        // 5 minutes after Dhuhr Adhan -> should be in IqamaCountdown (default Dhuhr Iqama is 15 min)
        val duringIqama = dhuhr.adhanTime.plus(5, ChronoUnit.MINUTES)
        val status = PrayerTimeCalculator.getActiveStatus(duringIqama, today, tomorrow)
        assertTrue(status is ActivePrayerStatus.IqamaCountdown)
        assertEquals(PrayerType.DHUHR, (status as ActivePrayerStatus.IqamaCountdown).prayer)

        // 20 minutes after Dhuhr Adhan -> should be NextAdhan(ASR)
        val afterIqama = dhuhr.adhanTime.plus(20, ChronoUnit.MINUTES)
        val nextStatus = PrayerTimeCalculator.getActiveStatus(afterIqama, today, tomorrow)
        assertTrue(nextStatus is ActivePrayerStatus.NextAdhan)
        assertEquals(PrayerType.ASR, (nextStatus as ActivePrayerStatus.NextAdhan).prayer)
    }

    @Test
    fun autoDetectMethodByRegionMatchesOfficialAuthority() {
        assertEquals(
            CalculationMethodOption.EGYPTIAN,
            CitiesRepository.detectMethodForCoordinates(30.0444, 31.2357)
        )
        assertEquals(
            CalculationMethodOption.UMM_AL_QURA,
            CitiesRepository.detectMethodForCoordinates(24.7136, 46.6753)
        )
        assertEquals(
            CalculationMethodOption.DUBAI,
            CitiesRepository.detectMethodForCoordinates(25.2048, 55.2708)
        )
    }
}
