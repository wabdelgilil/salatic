package com.salatic.app.data.local

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.salatic.app.data.model.CalculationMethodOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedLocation(
    val cityNameAr: String,
    val cityNameEn: String,
    val latitude: Double,
    val longitude: Double,
    val method: CalculationMethodOption
)

/**
 * Lightweight, GPS-free location detector:
 * 1. Tries Android Network / Fused / Passive coarse location (works indoors, no GPS needed).
 * 2. Falls back to HTTPS IP geolocation (works even if Android Location toggle is completely OFF).
 */
class LocationHelper(private val context: Context) {

    fun hasCoarseLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun detectLocation(): DetectedLocation? = withContext(Dispatchers.IO) {
        // 1. Try coarse/network LocationManager if permission is granted
        if (hasCoarseLocationPermission()) {
            val loc = getNetworkOrCoarseLocation()
            if (loc != null) {
                return@withContext resolveDetectedLocation(loc.latitude, loc.longitude, null)
            }
        }

        // 2. Fallback: IP-based city detection (works even with Location/GPS turned OFF)
        fetchLocationFromIp()
    }

    @SuppressLint("MissingPermission")
    private suspend fun getNetworkOrCoarseLocation(): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lm.allProviders.contains(LocationManager.FUSED_PROVIDER)) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (lm.allProviders.contains(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
            if (lm.allProviders.contains(LocationManager.PASSIVE_PROVIDER)) {
                add(LocationManager.PASSIVE_PROVIDER)
            }
        }

        // First check if a recent last-known location exists (< 24 hours old)
        val now = System.currentTimeMillis()
        var bestLast: Location? = null
        for (provider in candidateProviders) {
            val last = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (now - last.time < 24 * 60 * 60 * 1000L) {
                if (bestLast == null || last.time > bestLast.time) {
                    bestLast = last
                }
            }
        }
        if (bestLast != null) return bestLast

        // Otherwise request a single quick network/fused fix (4 seconds timeout)
        val activeProvider = candidateProviders.firstOrNull { provider ->
            provider != LocationManager.PASSIVE_PROVIDER && runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
        } ?: return null

        return withTimeoutOrNull(4_000L) {
            suspendCancellableCoroutine { cont ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val cancelSignal = CancellationSignal()
                    cont.invokeOnCancellation { cancelSignal.cancel() }
                    runCatching {
                        lm.getCurrentLocation(
                            activeProvider,
                            cancelSignal,
                            context.mainExecutor
                        ) { location ->
                            if (cont.isActive) cont.resume(location)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                } else {
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            lm.removeUpdates(this)
                            if (cont.isActive) cont.resume(location)
                        }
                    }
                    cont.invokeOnCancellation { lm.removeUpdates(listener) }
                    runCatching {
                        @Suppress("DEPRECATION")
                        lm.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }
    }

    private fun fetchLocationFromIp(): DetectedLocation? {
        return runCatching {
            val url = URL("https://ipwho.is/")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5_000
                readTimeout = 5_000
                requestMethod = "GET"
            }
            try {
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                if (!json.optBoolean("success", false)) return null
                val lat = json.optDouble("latitude", Double.NaN)
                val lon = json.optDouble("longitude", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) return null
                val cityEn = json.optString("city", "").takeIf { it.isNotBlank() }
                resolveDetectedLocation(lat, lon, cityEn)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun resolveDetectedLocation(
        latitude: Double,
        longitude: Double,
        fallbackCityEn: String?
    ): DetectedLocation {
        val nearest = CitiesRepository.findNearestCity(latitude, longitude, maxDistanceKm = 60.0)
        val method = CitiesRepository.detectMethodForCoordinates(latitude, longitude)

        if (nearest != null) {
            return DetectedLocation(
                cityNameAr = nearest.nameAr,
                cityNameEn = nearest.nameEn,
                latitude = latitude,
                longitude = longitude,
                method = method
            )
        }

        val geoAr = reverseGeocodeCity(latitude, longitude, Locale("ar"))
        val geoEn = reverseGeocodeCity(latitude, longitude, Locale.ENGLISH)

        val en = geoEn ?: fallbackCityEn ?: String.format(Locale.US, "%.2f, %.2f", latitude, longitude)
        val ar = geoAr ?: en

        return DetectedLocation(
            cityNameAr = ar,
            cityNameEn = en,
            latitude = latitude,
            longitude = longitude,
            method = method
        )
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeCity(latitude: Double, longitude: Double, locale: Locale): String? {
        return runCatching {
            if (!Geocoder.isPresent()) return null
            val geocoder = Geocoder(context, locale)
            val results = geocoder.getFromLocation(latitude, longitude, 1)
            val addr = results?.firstOrNull() ?: return null
            addr.locality ?: addr.subAdminArea ?: addr.adminArea
        }.getOrNull()
    }
}
