package com.example.core

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs

data class GlobalCityPreset(
    val nameArabic: String,
    val countryArabic: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
) {
    val displayLabel: String get() = "$nameArabic، $countryArabic"
}

sealed interface GpsFixResult {
    data class Success(
        val latitude: Double,
        val longitude: Double,
        val label: String,
        val timeZoneId: String,
        val accuracyMeters: Float?
    ) : GpsFixResult

    data class Unavailable(val reasonArabic: String) : GpsFixResult
}

object GlobalLocationHelper {

    val globalCities: List<GlobalCityPreset> = listOf(
        GlobalCityPreset("مكة المكرمة", "السعودية", 21.3891, 39.8579, "Asia/Riyadh"),
        GlobalCityPreset("المدينة المنورة", "السعودية", 24.5247, 39.5692, "Asia/Riyadh"),
        GlobalCityPreset("الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
        GlobalCityPreset("جدة", "السعودية", 21.4858, 39.1925, "Asia/Riyadh"),
        GlobalCityPreset("القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo"),
        GlobalCityPreset("الإسكندرية", "مصر", 31.2001, 29.9187, "Africa/Cairo"),
        GlobalCityPreset("القدس الشريف", "فلسطين", 31.7683, 35.2137, "Asia/Jerusalem"),
        GlobalCityPreset("عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
        GlobalCityPreset("دمشق", "سوريا", 33.5138, 36.2765, "Asia/Damascus"),
        GlobalCityPreset("بغداد", "العراق", 33.3152, 44.3661, "Asia/Baghdad"),
        GlobalCityPreset("الكويت", "الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        GlobalCityPreset("الدوحة", "قطر", 25.2854, 51.5310, "Asia/Qatar"),
        GlobalCityPreset("دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
        GlobalCityPreset("أبوظبي", "الإمارات", 24.4539, 54.3773, "Asia/Dubai"),
        GlobalCityPreset("المنامة", "البحرين", 26.2285, 50.5860, "Asia/Bahrain"),
        GlobalCityPreset("مسقط", "عُمان", 23.5880, 58.3829, "Asia/Muscat"),
        GlobalCityPreset("صنعاء", "اليمن", 15.3694, 44.1910, "Asia/Aden"),
        GlobalCityPreset("الخرطوم", "السودان", 15.5007, 32.5599, "Africa/Khartoum"),
        GlobalCityPreset("تونس", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        GlobalCityPreset("الجزائر", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        GlobalCityPreset("الرباط", "المغرب", 34.0209, -6.8416, "Africa/Casablanca"),
        GlobalCityPreset("إسطنبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul"),
        GlobalCityPreset("لندن", "المملكة المتحدة", 51.5072, -0.1276, "Europe/London"),
        GlobalCityPreset("باريس", "فرنسا", 48.8566, 2.3522, "Europe/Paris"),
        GlobalCityPreset("برلين", "ألمانيا", 52.5200, 13.4050, "Europe/Berlin"),
        GlobalCityPreset("ستوكهولم", "السويد", 59.3293, 18.0686, "Europe/Stockholm"),
        GlobalCityPreset("أوسلو", "النرويج", 59.9139, 10.7522, "Europe/Oslo"),
        GlobalCityPreset("موسكو", "روسيا", 55.7558, 37.6173, "Europe/Moscow"),
        GlobalCityPreset("كوالالمبور", "ماليزيا", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        GlobalCityPreset("جاكرتا", "إندونيسيا", -6.2088, 106.8456, "Asia/Jakarta"),
        GlobalCityPreset("إسلام آباد", "باكستان", 33.6844, 73.0479, "Asia/Karachi"),
        GlobalCityPreset("نيودلهي", "الهند", 28.6139, 77.2090, "Asia/Kolkata"),
        GlobalCityPreset("طوكيو", "اليابان", 35.6762, 139.6503, "Asia/Tokyo"),
        GlobalCityPreset("نيويورك", "الولايات المتحدة", 40.7128, -74.0060, "America/New_York"),
        GlobalCityPreset("لوس أنجلوس", "الولايات المتحدة", 34.0522, -118.2437, "America/Los_Angeles"),
        GlobalCityPreset("تورنتو", "كندا", 43.6532, -79.3832, "America/Toronto"),
        GlobalCityPreset("سيدني", "أستراليا", -33.8688, 151.2093, "Australia/Sydney")
    )

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasFineLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun formatCoordinatesArabic(latitude: Double, longitude: Double): String {
        val latDir = if (latitude >= 0) "ش" else "ج"
        val lngDir = if (longitude >= 0) "ق" else "غ"
        return String.format(
            Locale.US,
            "%.4f° %s، %.4f° %s",
            abs(latitude),
            latDir,
            abs(longitude),
            lngDir
        )
    }

    @SuppressLint("MissingPermission")
    suspend fun resolveCurrentGpsLocation(context: Context): GpsFixResult {
        if (!hasLocationPermission(context)) {
            return GpsFixResult.Unavailable("يرجى السماح بإذن الموقع (GPS) لحساب مواقيت الصلاة بدقة في مكانك الحالي.")
        }

        val appContext = context.applicationContext
        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

        // 1. Try Play Services FusedLocationProviderClient high-accuracy current location
        val fusedCurrent = withTimeoutOrNull(3500L) {
            fetchFusedCurrentLocation(appContext)
        } ?: withTimeoutOrNull(4500L) {
            // 2. Active single-update via FusedLocationProviderClient for cold/indoor GPS locks
            fetchFusedActiveSingleUpdate(appContext)
        }

        // 3. Fallback to Android native LocationManager live fix (works offline via GPS satellites & on AOSP/Huawei)
        val liveNative = fusedCurrent ?: withTimeoutOrNull(4000L) {
            fetchNativeCurrentLocation(appContext, locationManager)
        }
        // 4. Fallback to freshest cached location from Fused or LocationManager
        val resolved = liveNative
            ?: fetchFusedLastLocation(appContext)
            ?: getBestLastKnownLocation(locationManager)

        if (resolved == null) {
            val isProviderEnabled = locationManager?.let { lm ->
                LocationManagerCompat.isLocationEnabled(lm)
            } ?: true
            return if (!isProviderEnabled) {
                GpsFixResult.Unavailable("خدمة الموقع (GPS) مغلقة في الجهاز — يرجى تفعيل الموقع أو اختيار مدينتك من القائمة.")
            } else {
                GpsFixResult.Unavailable("لم يتم التقاط إشارة GPS بعد (حاول بالقرب من نافذة أو اختر مدينتك يدويًا).")
            }
        }

        val label = reverseGeocodeCityName(appContext, resolved.latitude, resolved.longitude)
            ?: "موقعك عبر GPS (${formatCoordinatesArabic(resolved.latitude, resolved.longitude)})"

        return GpsFixResult.Success(
            latitude = resolved.latitude,
            longitude = resolved.longitude,
            label = label,
            timeZoneId = java.util.TimeZone.getDefault().id,
            accuracyMeters = if (resolved.hasAccuracy()) resolved.accuracy else null
        )
    }

    /**
     * Fast auto-location resolver tailored for Home Screen Widget background updates
     * (runs within AppWidgetProvider.goAsync time budget).
     */
    @SuppressLint("MissingPermission")
    suspend fun resolveWidgetAutoLocation(context: Context): GpsFixResult {
        if (!hasLocationPermission(context)) {
            return GpsFixResult.Unavailable("إذن الموقع غير مفعّل")
        }
        val appContext = context.applicationContext
        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

        val cachedFused = withTimeoutOrNull(1200L) { fetchFusedLastLocation(appContext) }
        val resolved = cachedFused
            ?: withTimeoutOrNull(2500L) { fetchFusedCurrentLocation(appContext) }
            ?: getBestLastKnownLocation(locationManager)
            ?: return GpsFixResult.Unavailable("تعذر التقاط الموقع تلقائيًا")

        val label = reverseGeocodeCityName(appContext, resolved.latitude, resolved.longitude)
            ?: "موقعك عبر GPS (${formatCoordinatesArabic(resolved.latitude, resolved.longitude)})"

        return GpsFixResult.Success(
            latitude = resolved.latitude,
            longitude = resolved.longitude,
            label = label,
            timeZoneId = java.util.TimeZone.getDefault().id,
            accuracyMeters = if (resolved.hasAccuracy()) resolved.accuracy else null
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedCurrentLocation(context: Context): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                val priority = if (hasFineLocationPermission(context)) {
                    Priority.PRIORITY_HIGH_ACCURACY
                } else {
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY
                }
                client.getCurrentLocation(priority, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedActiveSingleUpdate(context: Context): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val priority = if (hasFineLocationPermission(context)) {
                    Priority.PRIORITY_HIGH_ACCURACY
                } else {
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY
                }
                val request = LocationRequest.Builder(priority, 1000L)
                    .setMinUpdateIntervalMillis(500L)
                    .setWaitForAccurateLocation(priority == Priority.PRIORITY_HIGH_ACCURACY)
                    .setMaxUpdates(1)
                    .build()

                val callback = object : LocationCallback() {
                    override fun onLocationResult(result: LocationResult) {
                        client.removeLocationUpdates(this)
                        if (cont.isActive) cont.resume(result.lastLocation)
                    }
                }
                cont.invokeOnCancellation {
                    try {
                        client.removeLocationUpdates(callback)
                    } catch (_: Throwable) {
                    }
                }
                client.requestLocationUpdates(request, callback, Looper.getMainLooper())
                    .addOnFailureListener {
                        client.removeLocationUpdates(callback)
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedLastLocation(context: Context): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                LocationServices.getFusedLocationProviderClient(context).lastLocation
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun fetchNativeCurrentLocation(
        context: Context,
        locationManager: LocationManager?
    ): Location? {
        if (locationManager == null) return null
        val providers = buildList {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER)
            ) {
                add(LocationManager.FUSED_PROVIDER)
            }
        }
        for (provider in providers) {
            val loc = withTimeoutOrNull(2200L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    try {
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        LocationManagerCompat.getCurrentLocation(
                            locationManager,
                            provider,
                            signal,
                            ContextCompat.getMainExecutor(context)
                        ) { result ->
                            if (cont.isActive) cont.resume(result)
                        }
                    } catch (_: Throwable) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (loc != null) return loc
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(locationManager: LocationManager?): Location? {
        if (locationManager == null) return null
        val candidates = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).mapNotNull { provider ->
            try {
                locationManager.getLastKnownLocation(provider)
            } catch (_: Throwable) {
                null
            }
        }
        return candidates.maxByOrNull { it.time }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeCityName(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String? = withContext(Dispatchers.IO) {
        try {
            if (!Geocoder.isPresent()) return@withContext null
            val geocoder = Geocoder(context, Locale.forLanguageTag("ar"))
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            val addr = addresses?.firstOrNull() ?: return@withContext null
            val city = listOfNotNull(addr.locality, addr.subAdminArea, addr.adminArea)
                .firstOrNull { it.isNotBlank() }
            val country = addr.countryName?.takeIf { it.isNotBlank() }
            when {
                city != null && country != null -> "$city، $country (GPS)"
                city != null -> "$city (GPS)"
                country != null -> "$country (GPS)"
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }
}
