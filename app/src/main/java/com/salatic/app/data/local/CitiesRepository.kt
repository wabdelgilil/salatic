package com.salatic.app.data.local

import com.salatic.app.data.model.CalculationMethodOption
import com.salatic.app.data.model.City
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object CitiesRepository {

    val cities: List<City> = listOf(
        // Saudi Arabia
        City("مكة المكرمة", "Makkah", "السعودية", "Saudi Arabia", 21.4225, 39.8262, CalculationMethodOption.UMM_AL_QURA),
        City("المدينة المنورة", "Madinah", "السعودية", "Saudi Arabia", 24.4672, 39.6111, CalculationMethodOption.UMM_AL_QURA),
        City("الرياض", "Riyadh", "السعودية", "Saudi Arabia", 24.7136, 46.6753, CalculationMethodOption.UMM_AL_QURA),
        City("جدة", "Jeddah", "السعودية", "Saudi Arabia", 21.4858, 39.1925, CalculationMethodOption.UMM_AL_QURA),
        City("الدمام", "Dammam", "السعودية", "Saudi Arabia", 26.4207, 50.0888, CalculationMethodOption.UMM_AL_QURA),
        City("الخبر", "Khobar", "السعودية", "Saudi Arabia", 26.2172, 50.1971, CalculationMethodOption.UMM_AL_QURA),
        City("أبها", "Abha", "السعودية", "Saudi Arabia", 18.2164, 42.5053, CalculationMethodOption.UMM_AL_QURA),
        City("تبوك", "Tabuk", "السعودية", "Saudi Arabia", 28.3838, 36.5550, CalculationMethodOption.UMM_AL_QURA),

        // Egypt
        City("القاهرة", "Cairo", "مصر", "Egypt", 30.0444, 31.2357, CalculationMethodOption.EGYPTIAN),
        City("الإسكندرية", "Alexandria", "مصر", "Egypt", 31.2001, 29.9187, CalculationMethodOption.EGYPTIAN),
        City("الجيزة", "Giza", "مصر", "Egypt", 30.0131, 31.2089, CalculationMethodOption.EGYPTIAN),
        City("المنصورة", "Mansoura", "مصر", "Egypt", 31.0409, 31.3785, CalculationMethodOption.EGYPTIAN),
        City("طنطا", "Tanta", "مصر", "Egypt", 30.7865, 31.0004, CalculationMethodOption.EGYPTIAN),
        City("بورسعيد", "Port Said", "مصر", "Egypt", 31.2653, 32.3019, CalculationMethodOption.EGYPTIAN),
        City("السويس", "Suez", "مصر", "Egypt", 29.9668, 32.5498, CalculationMethodOption.EGYPTIAN),
        City("أسيوط", "Asyut", "مصر", "Egypt", 27.1809, 31.1837, CalculationMethodOption.EGYPTIAN),
        City("الأقصر", "Luxor", "مصر", "Egypt", 25.6872, 32.6396, CalculationMethodOption.EGYPTIAN),
        City("أسوان", "Aswan", "مصر", "Egypt", 24.0889, 32.8998, CalculationMethodOption.EGYPTIAN),
        City("شرم الشيخ", "Sharm El Sheikh", "مصر", "Egypt", 27.9158, 34.3300, CalculationMethodOption.EGYPTIAN),

        // Gulf
        City("دبي", "Dubai", "الإمارات", "UAE", 25.2048, 55.2708, CalculationMethodOption.DUBAI),
        City("أبوظبي", "Abu Dhabi", "الإمارات", "UAE", 24.4539, 54.3773, CalculationMethodOption.DUBAI),
        City("الشارقة", "Sharjah", "الإمارات", "UAE", 25.3463, 55.4209, CalculationMethodOption.DUBAI),
        City("الدوحة", "Doha", "قطر", "Qatar", 25.2854, 51.5310, CalculationMethodOption.QATAR),
        City("الكويت", "Kuwait City", "الكويت", "Kuwait", 29.3759, 47.9774, CalculationMethodOption.KUWAIT),
        City("المنامة", "Manama", "البحرين", "Bahrain", 26.2285, 50.5860, CalculationMethodOption.UMM_AL_QURA),
        City("مسقط", "Muscat", "عُمان", "Oman", 23.5880, 58.3829, CalculationMethodOption.UMM_AL_QURA),

        // Levant & Iraq & Yemen
        City("عمّان", "Amman", "الأردن", "Jordan", 31.9454, 35.9284, CalculationMethodOption.MWL),
        City("القدس", "Jerusalem", "فلسطين", "Palestine", 31.7683, 35.2137, CalculationMethodOption.MWL),
        City("غزة", "Gaza", "فلسطين", "Palestine", 31.5017, 34.4668, CalculationMethodOption.EGYPTIAN),
        City("بيروت", "Beirut", "لبنان", "Lebanon", 33.8938, 35.5018, CalculationMethodOption.EGYPTIAN),
        City("دمشق", "Damascus", "سوريا", "Syria", 33.5138, 36.2765, CalculationMethodOption.EGYPTIAN),
        City("بغداد", "Baghdad", "العراق", "Iraq", 33.3152, 44.3661, CalculationMethodOption.MWL),
        City("أربيل", "Erbil", "العراق", "Iraq", 36.1911, 44.0092, CalculationMethodOption.MWL),
        City("صنعاء", "Sana'a", "اليمن", "Yemen", 15.3694, 44.1910, CalculationMethodOption.UMM_AL_QURA),

        // North Africa
        City("الخرطوم", "Khartoum", "السودان", "Sudan", 15.5007, 32.5599, CalculationMethodOption.EGYPTIAN),
        City("طرابلس", "Tripoli", "ليبيا", "Libya", 32.8872, 13.1913, CalculationMethodOption.EGYPTIAN),
        City("تونس", "Tunis", "تونس", "Tunisia", 36.8065, 10.1815, CalculationMethodOption.MWL),
        City("الجزائر", "Algiers", "الجزائر", "Algeria", 36.7538, 3.0588, CalculationMethodOption.MWL),
        City("الرباط", "Rabat", "المغرب", "Morocco", 34.0209, -6.8416, CalculationMethodOption.MWL),
        City("الدار البيضاء", "Casablanca", "المغرب", "Morocco", 33.5731, -7.5898, CalculationMethodOption.MWL),

        // International
        City("إسطنبول", "Istanbul", "تركيا", "Turkey", 41.0082, 28.9784, CalculationMethodOption.TURKEY),
        City("أنقرة", "Ankara", "تركيا", "Turkey", 39.9334, 32.8597, CalculationMethodOption.TURKEY),
        City("كراتشي", "Karachi", "باكستان", "Pakistan", 24.8607, 67.0011, CalculationMethodOption.KARACHI),
        City("لاهور", "Lahore", "باكستان", "Pakistan", 31.5204, 74.3587, CalculationMethodOption.KARACHI),
        City("كوالالمبور", "Kuala Lumpur", "ماليزيا", "Malaysia", 3.1390, 101.6869, CalculationMethodOption.MWL),
        City("جاكرتا", "Jakarta", "إندونيسيا", "Indonesia", -6.2088, 106.8456, CalculationMethodOption.MWL),
        City("لندن", "London", "المملكة المتحدة", "UK", 51.5072, -0.1276, CalculationMethodOption.MWL),
        City("باريس", "Paris", "فرنسا", "France", 48.8566, 2.3522, CalculationMethodOption.MWL),
        City("برلين", "Berlin", "ألمانيا", "Germany", 52.5200, 13.4050, CalculationMethodOption.MWL),
        City("نيويورك", "New York", "أمريكا", "USA", 40.7128, -74.0060, CalculationMethodOption.ISNA),
        City("تورنتو", "Toronto", "كندا", "Canada", 43.6532, -79.3832, CalculationMethodOption.ISNA)
    )

    fun search(query: String): List<City> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return cities
        return cities.filter {
            it.nameAr.lowercase().contains(q) ||
                it.nameEn.lowercase().contains(q) ||
                it.countryAr.lowercase().contains(q) ||
                it.countryEn.lowercase().contains(q)
        }
    }

    /**
     * Finds the closest known city within [maxDistanceKm].
     */
    fun findNearestCity(latitude: Double, longitude: Double, maxDistanceKm: Double = 80.0): City? {
        var best: City? = null
        var bestDist = Double.MAX_VALUE
        for (city in cities) {
            val d = haversineKm(latitude, longitude, city.latitude, city.longitude)
            if (d < bestDist) {
                bestDist = d
                best = city
            }
        }
        return if (bestDist <= maxDistanceKm) best else null
    }

    /**
     * Automatically chooses the most appropriate official calculation method based on coordinates.
     */
    fun detectMethodForCoordinates(latitude: Double, longitude: Double): CalculationMethodOption {
        val nearest = findNearestCity(latitude, longitude, maxDistanceKm = 350.0)
        if (nearest != null) return nearest.defaultMethod

        return when {
            // Egypt & Sudan
            latitude in 12.0..32.0 && longitude in 24.0..36.0 -> CalculationMethodOption.EGYPTIAN
            // Saudi Arabia & Yemen & Oman
            latitude in 12.0..32.5 && longitude in 36.0..60.0 -> CalculationMethodOption.UMM_AL_QURA
            // Turkey
            latitude in 36.0..42.5 && longitude in 26.0..45.0 -> CalculationMethodOption.TURKEY
            // Pakistan / India
            latitude in 8.0..37.0 && longitude in 60.0..88.0 -> CalculationMethodOption.KARACHI
            // North America
            latitude in 24.0..72.0 && longitude in -170.0..-50.0 -> CalculationMethodOption.ISNA
            else -> CalculationMethodOption.MWL
        }
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
