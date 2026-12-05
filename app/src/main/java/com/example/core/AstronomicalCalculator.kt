package com.example.core

import android.icu.util.IslamicCalendar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class PrayerCalculationMethod(
    val id: String,
    val labelArabic: String,
    val shortLabelArabic: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val isIshaFixedMinutes: Boolean = false,
    val fixedIshaMinutes: Int = 90
) {
    AUTO("auto", "تلقائي حسب موقع GPS", "تلقائي (GPS)", 18.0, 17.0),
    UMM_AL_QURA("umm_al_qura", "أم القرى (مكة والخليج)", "أم القرى", 18.5, 0.0, isIshaFixedMinutes = true, fixedIshaMinutes = 90),
    EGYPT("egypt", "الهيئة المصرية العامة للمساحة", "الهيئة المصرية", 19.5, 17.5),
    MWL("mwl", "رابطة العالم الإسلامي (أوروبا والعالم)", "رابطة العالم الإسلامي", 18.0, 17.0),
    ISNA("isna", "الجمعية الإسلامية بأمريكا الشمالية (ISNA)", "ISNA", 15.0, 15.0),
    KARACHI("karachi", "جامعة العلوم الإسلامية بكراتشي", "كراتشي", 18.0, 18.0);

    companion object {
        fun fromId(id: String): PrayerCalculationMethod =
            entries.firstOrNull { it.id == id } ?: AUTO

        fun resolveForCoordinates(latitude: Double, longitude: Double): PrayerCalculationMethod {
            if (!latitude.isFinite() || !longitude.isFinite()) return EGYPT
            return when {
                // Arabian Peninsula / Gulf -> Umm al-Qura
                latitude in 12.0..32.5 && longitude in 34.5..60.0 -> UMM_AL_QURA
                // North America -> ISNA
                latitude in 15.0..72.0 && longitude in -170.0..-50.0 -> ISNA
                // South Asia -> Karachi
                latitude in 5.0..37.5 && longitude in 60.0..97.5 -> KARACHI
                // Egypt, Levant & Africa -> Egyptian General Authority of Survey
                latitude in -35.0..37.5 && longitude in -18.0..39.0 -> EGYPT
                // Europe, SE Asia, East Asia, Oceania, South America -> Muslim World League
                else -> MWL
            }
        }
    }
}

enum class AsrMadhhab(
    val id: String,
    val labelArabic: String,
    val shadowFactor: Double
) {
    SHAFI("shafi", "الجمهور (الشافعي والمالكي والحنبلي)", 1.0),
    HANAFI("hanafi", "المذهب الحنفي", 2.0);

    companion object {
        fun fromId(id: String): AsrMadhhab =
            entries.firstOrNull { it.id == id } ?: SHAFI
    }
}

data class PrayerTimesResult(
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val nextPrayerName: String,
    val nextPrayerTime: String,
    val countdownText: String,
    val isAfterSunset: Boolean,
    val minutesUntilMaghrib: Int,
    val activeMethodLabel: String = "",
    val activeMadhhabLabel: String = "",
    val coordinatesSummary: String = "",
    val timeZoneLabel: String = "",
    val minutesRemaining: Int = 0,
    val millisUntilNextPrayer: Long = 0L
)

data class HijriDateInfo(
    val day: Int,
    val monthNumber: Int, // 1..12 (9 is Ramadan)
    val monthNameArabic: String,
    val year: Int,
    val formattedArabic: String,
    val isRamadan: Boolean,
    val isWhiteDays: Boolean,
    val isFriday: Boolean
)

object AstronomicalCalculator {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    private val hijriMonths = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Float {
        val safeLat = if (latitude.isFinite()) latitude.coerceIn(-89.9, 89.9) else 30.0444
        val safeLng = if (longitude.isFinite()) longitude.coerceIn(-180.0, 180.0) else 31.2357
        val phi1 = Math.toRadians(safeLat)
        val phi2 = Math.toRadians(KAABA_LAT)
        val deltaLambda = Math.toRadians(KAABA_LNG - safeLng)
        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val bearing = Math.toDegrees(atan2(y, x))
        return ((bearing + 360.0) % 360.0).toFloat()
    }

    fun calculateDistanceToKaabaKm(latitude: Double, longitude: Double): Int {
        val safeLat = if (latitude.isFinite()) latitude.coerceIn(-89.9, 89.9) else 30.0444
        val safeLng = if (longitude.isFinite()) longitude.coerceIn(-180.0, 180.0) else 31.2357
        val dLat = Math.toRadians(KAABA_LAT - safeLat)
        val dLon = Math.toRadians(KAABA_LNG - safeLng)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(safeLat)) * cos(Math.toRadians(KAABA_LAT)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return (EARTH_RADIUS_KM * c).roundToInt()
    }

    fun getHijriDateInfo(now: Calendar = Calendar.getInstance()): HijriDateInfo {
        val islamic = IslamicCalendar()
        islamic.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        islamic.timeInMillis = now.timeInMillis
        val day = islamic.get(IslamicCalendar.DAY_OF_MONTH)
        val month0 = islamic.get(IslamicCalendar.MONTH)
        val year = islamic.get(IslamicCalendar.YEAR)
        val monthName = hijriMonths.getOrElse(month0) { "رمضان" }
        val dayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        return HijriDateInfo(
            day = day,
            monthNumber = month0 + 1,
            monthNameArabic = monthName,
            year = year,
            formattedArabic = "$day $monthName $year هـ",
            isRamadan = (month0 == 8),
            isWhiteDays = day in 13..15,
            isFriday = dayOfWeek == Calendar.FRIDAY
        )
    }

    fun getGregorianDateArabic(now: Date = Date()): String {
        val sdf = SimpleDateFormat("EEEE d MMMM yyyy", Locale.forLanguageTag("ar"))
        return sdf.format(now)
    }

    fun calculatePrayerTimes(
        latitude: Double = 30.0444, // Default Cairo until GPS or city selection updates it
        longitude: Double = 31.2357,
        now: Calendar = Calendar.getInstance(),
        timeZone: TimeZone? = null,
        calculationMethod: PrayerCalculationMethod = PrayerCalculationMethod.AUTO,
        asrMadhhab: AsrMadhhab = AsrMadhhab.SHAFI
    ): PrayerTimesResult {
        val clampedLat = if (latitude.isFinite()) latitude.coerceIn(-89.9, 89.9) else 30.0444
        val clampedLng = if (longitude.isFinite()) longitude.coerceIn(-180.0, 180.0) else 31.2357
        val effectiveTz = timeZone ?: now.timeZone ?: TimeZone.getDefault()
        val localCal = Calendar.getInstance(effectiveTz).apply {
            timeInMillis = now.timeInMillis
        }

        val tzOffsetHours = effectiveTz.getOffset(localCal.timeInMillis) / 3_600_000.0
        val jd = julianDay(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH) + 1,
            localCal.get(Calendar.DAY_OF_MONTH)
        )
        val d = jd - 2451545.0
        val g = Math.toRadians((357.529 + 0.98560028 * d) % 360.0)
        val q = (280.459 + 0.98564736 * d) % 360.0
        val l = Math.toRadians((q + 1.915 * sin(g) + 0.020 * sin(2 * g)) % 360.0)
        val e = Math.toRadians(23.439 - 0.00000036 * d)
        val ra = Math.toDegrees(atan2(cos(e) * sin(l), cos(l))) / 15.0
        val eqt = (q / 15.0) - fixHour(ra)
        val decl = asin(sin(e) * sin(l))

        val effectiveMethod = if (calculationMethod == PrayerCalculationMethod.AUTO) {
            PrayerCalculationMethod.resolveForCoordinates(clampedLat, clampedLng)
        } else {
            calculationMethod
        }

        val dhuhrHours = fixHour(12.0 + tzOffsetHours - clampedLng / 15.0 - eqt)

        // Sunrise & Maghrib with polar-latitude protection
        val sunCosH = rawCosHourAngle(clampedLat, decl, -0.833)
        val halfDayHours = when {
            sunCosH in -0.9999..0.9999 -> Math.toDegrees(acos(sunCosH)) / 15.0
            sunCosH < -0.9999 -> 10.5 // Polar summer twilight baseline
            else -> 2.5 // Polar winter baseline
        }
        val sunriseHours = dhuhrHours - halfDayHours
        val maghribHours = dhuhrHours + halfDayHours
        val nightHours = (24.0 - (maghribHours - sunriseHours)).coerceIn(2.0, 22.0)

        // Fajr with high-latitude Angle-Based (angle/60 of night) fallback
        val fajrCosH = rawCosHourAngle(clampedLat, decl, -effectiveMethod.fajrAngle)
        val fajrHours = if (fajrCosH in -0.999..0.999) {
            val rawHalf = Math.toDegrees(acos(fajrCosH)) / 15.0
            val twilightGap = rawHalf - halfDayHours
            if (twilightGap in 0.2..(nightHours * 0.48)) {
                dhuhrHours - rawHalf
            } else {
                sunriseHours - nightHours * (effectiveMethod.fajrAngle / 60.0)
            }
        } else {
            sunriseHours - nightHours * (effectiveMethod.fajrAngle / 60.0)
        }

        // Asr (Shafi/Jumhur factor=1.0, Hanafi factor=2.0)
        val asrAltDeg = Math.toDegrees(
            atan2(1.0, asrMadhhab.shadowFactor + tan(abs(Math.toRadians(clampedLat) - decl)))
        )
        val asrCosH = rawCosHourAngle(clampedLat, decl, asrAltDeg)
        val asrHalf = if (asrCosH in -0.9999..0.9999) {
            Math.toDegrees(acos(asrCosH)) / 15.0
        } else {
            halfDayHours * 0.58
        }
        val asrHours = dhuhrHours + asrHalf

        // Isha (Fixed minutes for Umm al-Qura or Astronomical + High-Latitude fallback)
        val ishaHours = if (effectiveMethod.isIshaFixedMinutes) {
            val isRamadan = getHijriDateInfo(localCal).isRamadan
            val ishaMinutes = if (isRamadan) 120.0 else effectiveMethod.fixedIshaMinutes.toDouble()
            maghribHours + (ishaMinutes / 60.0)
        } else {
            val ishaCosH = rawCosHourAngle(clampedLat, decl, -effectiveMethod.ishaAngle)
            if (ishaCosH in -0.999..0.999) {
                val rawHalf = Math.toDegrees(acos(ishaCosH)) / 15.0
                val twilightGap = rawHalf - halfDayHours
                if (twilightGap in 0.2..(nightHours * 0.48)) {
                    dhuhrHours + rawHalf
                } else {
                    maghribHours + nightHours * (effectiveMethod.ishaAngle / 60.0)
                }
            } else {
                maghribHours + nightHours * (effectiveMethod.ishaAngle / 60.0)
            }
        }

        val currentHours = localCal.get(Calendar.HOUR_OF_DAY) +
            localCal.get(Calendar.MINUTE) / 60.0 +
            localCal.get(Calendar.SECOND) / 3600.0

        val normFajr = fixHour(fajrHours)
        val normSunrise = fixHour(sunriseHours)
        val normDhuhr = fixHour(dhuhrHours)
        val normAsr = fixHour(asrHours)
        val normMaghrib = fixHour(maghribHours)
        val normIsha = fixHour(ishaHours)

        val unwrappedSchedule = listOf(
            "الفجر" to normFajr,
            "الشروق" to maxOf(normSunrise, normFajr + 0.01),
            "الظهر" to maxOf(normDhuhr, normSunrise + 0.01),
            "العصر" to maxOf(normAsr, normDhuhr + 0.01),
            "المغرب" to maxOf(normMaghrib, normAsr + 0.01),
            "العشاء" to if (ishaHours >= 24.0) ishaHours else maxOf(normIsha, normMaghrib + 0.01)
        )

        val currentOffset = when {
            // When Isha falls after midnight (e.g. high-latitude summer solstice >= 24:00),
            // times right after 00:00 and before Isha are still waiting for tonight's Isha.
            ishaHours >= 24.0 && currentHours < (ishaHours - 24.0) && (ishaHours - 24.0) < normFajr ->
                "العشاء" to (ishaHours - 24.0)
            else ->
                unwrappedSchedule.firstOrNull { it.second > currentHours }
                    ?: ("الفجر" to (normFajr + 24.0))
        }

        val diffMillis = ((currentOffset.second - currentHours) * 3_600_000.0).toLong().coerceAtLeast(0L)
        val diffMinutes = (diffMillis / 60_000.0).roundToInt().coerceAtLeast(0)
        val hLeft = diffMinutes / 60
        val mLeft = diffMinutes % 60
        val countdown = if (hLeft > 0) "بعد $hLeft س و $mLeft د" else "بعد $mLeft دقيقة"

        val minsToMaghrib = ((normMaghrib - currentHours) * 60.0).roundToInt()
        val isNightNow = currentHours >= normMaghrib || currentHours < normFajr

        val tzOffsetWhole = tzOffsetHours.roundToInt()
        val tzSign = if (tzOffsetHours >= 0) "+" else "-"
        val tzText = if (abs(tzOffsetHours - tzOffsetWhole) < 0.05) {
            "UTC$tzSign${abs(tzOffsetWhole)}"
        } else {
            String.format(Locale.US, "UTC%s%.1f", tzSign, abs(tzOffsetHours))
        }

        return PrayerTimesResult(
            fajr = formatHours(normFajr),
            sunrise = formatHours(normSunrise),
            dhuhr = formatHours(normDhuhr),
            asr = formatHours(normAsr),
            maghrib = formatHours(normMaghrib),
            isha = formatHours(normIsha),
            nextPrayerName = currentOffset.first,
            nextPrayerTime = formatHours(currentOffset.second % 24.0),
            countdownText = countdown,
            isAfterSunset = isNightNow,
            minutesUntilMaghrib = minsToMaghrib.coerceAtLeast(0),
            activeMethodLabel = effectiveMethod.labelArabic,
            activeMadhhabLabel = asrMadhhab.labelArabic,
            coordinatesSummary = GlobalLocationHelper.formatCoordinatesArabic(clampedLat, clampedLng),
            timeZoneLabel = "$tzText (${effectiveTz.id})",
            minutesRemaining = diffMinutes,
            millisUntilNextPrayer = diffMillis
        )
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun rawCosHourAngle(latDeg: Double, declRad: Double, angleDeg: Double): Double {
        val latRad = Math.toRadians(latDeg)
        val angleRad = Math.toRadians(angleDeg)
        val denom = cos(latRad) * cos(declRad)
        if (abs(denom) < 1e-9) return 1.5
        return (sin(angleRad) - sin(latRad) * sin(declRad)) / denom
    }

    private fun fixHour(a: Double): Double {
        var v = a % 24.0
        if (v < 0) v += 24.0
        return v
    }

    private fun formatHours(hours: Double): String {
        val totalMinutes = (fixHour(hours) * 60.0).roundToInt()
        val h = (totalMinutes / 60) % 24
        val m = totalMinutes % 60
        val period = if (h < 12) "ص" else "م"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, period)
    }
}
