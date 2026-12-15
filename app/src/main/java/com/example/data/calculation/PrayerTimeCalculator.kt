package com.example.data.calculation

import java.util.Calendar
import java.util.Date
import kotlin.math.*

enum class CalculationMethod(val displayName: String, val fajrAngle: Double, val ishaUseAngle: Boolean, val ishaAngle: Double, val ishaIntervalMinutes: Int) {
    EGYPT("الهيئة المصرية العامة للمساحة", 19.5, true, 17.5, 0),
    UMM_AL_QURA("أم القرى (المملكة العربية السعودية)", 18.5, false, 0.0, 90),
    MWL("رابطة العالم الإسلامي", 18.0, true, 17.0, 0),
    KARACHI("جامعة العلوم الإسلامية بكراتشي", 18.0, true, 18.0, 0),
    ISNA("الجمعية الإسلامية لأمريكا الشمالية (ISNA)", 15.0, true, 15.0, 0)
}

enum class Madhab(val displayName: String) {
    SHAFI("الشافعي، المالكي، الحنبلي"),
    HANAFI("المذهب الحنفي")
}

data class Coordinates(val latitude: Double, val longitude: Double)

data class PrayerTimes(
    val fajr: Date,
    val sunrise: Date,
    val dhuhr: Date,
    val asr: Date,
    val maghrib: Date,
    val isha: Date
)

object PrayerTimeCalculator {

    /**
     * Applies the manual "summer time" +1h shift only when the device time zone is NOT already
     * observing daylight saving time on that day (the calculation already uses the device's
     * current UTC offset, so shifting again would double-count the hour).
     */
    fun applyManualDst(times: PrayerTimes, enabled: Boolean, calendar: Calendar): PrayerTimes {
        if (!enabled || calendar.timeZone.inDaylightTime(calendar.time)) return times
        val h = 3600000L
        return PrayerTimes(
            fajr = Date(times.fajr.time + h),
            sunrise = Date(times.sunrise.time + h),
            dhuhr = Date(times.dhuhr.time + h),
            asr = Date(times.asr.time + h),
            maghrib = Date(times.maghrib.time + h),
            isha = Date(times.isha.time + h)
        )
    }

    private fun d2r(d: Double): Double = d * Math.PI / 180.0
    private fun r2d(r: Double): Double = r * 180.0 / Math.PI

    private fun fixHour(h: Double): Double {
        if (h.isNaN() || h.isInfinite()) return 0.0
        var hours = h % 24.0
        if (hours < 0) hours += 24.0
        return hours
    }

    private fun getDayOfYear(calendar: Calendar): Int {
        return calendar.get(Calendar.DAY_OF_YEAR)
    }

    fun calculateTimes(
        coordinates: Coordinates,
        calendar: Calendar,
        method: CalculationMethod,
        madhab: Madhab,
        timeZoneOffsetHours: Double = (calendar.timeZone.getOffset(calendar.timeInMillis) / 3600000.0)
    ): PrayerTimes {
        val day = getDayOfYear(calendar)
        val lat = coordinates.latitude
        val lng = coordinates.longitude

        val julianDate = day.toDouble()

        // Mean anomaly g
        val g = d2r(357.529 + 0.98560028 * julianDate)
        // Mean longitude q
        val q = d2r(280.459 + 0.98564736 * julianDate)
        // Ecliptic longitude L
        val L = d2r(280.459 + 0.98564736 * julianDate + 1.915 * sin(g) + 0.020 * sin(2.0 * g))

        // Obliquity of ecliptic e
        val e = d2r(23.439 - 0.00000036 * julianDate)

        // Declination delta
        val delta = asin(sin(e) * sin(L)) // radians

        // Equation of Time in degrees
        var eotDeg = q - atan2(cos(e) * sin(L), cos(L))
        if (!eotDeg.isNaN() && !eotDeg.isInfinite()) {
            while (eotDeg < -Math.PI) eotDeg += 2 * Math.PI
            while (eotDeg > Math.PI) eotDeg -= 2 * Math.PI
        } else {
            eotDeg = 0.0
        }
        val eotMin = r2d(eotDeg) * 4.0 

        val baseTransitUT = 12.0 - (lng / 15.0) - (eotMin / 60.0)
        val transitLocal = fixHour(baseTransitUT + timeZoneOffsetHours)

        val hSunrise = calculateHourAngle(-0.833, lat, delta) ?: 2.15
        val sunriseLocal = fixHour(transitLocal - hSunrise)
        val sunsetLocal = fixHour(transitLocal + hSunrise)

        val hFajr = calculateHourAngle(-method.fajrAngle, lat, delta) ?: 1.5
        val fajrLocal = fixHour(transitLocal - hFajr)

        val ishaLocal = if (method.ishaUseAngle) {
            val hIsha = calculateHourAngle(-method.ishaAngle, lat, delta) ?: 1.5
            fixHour(transitLocal + hIsha)
        } else {
            fixHour(sunsetLocal + (method.ishaIntervalMinutes / 60.0))
        }

        val latRad = d2r(lat)
        val shadowMin = abs(tan(latRad - delta))
        val shadowRatio = if (madhab == Madhab.HANAFI) 2.0 + shadowMin else 1.0 + shadowMin
        
        val asrAngleRad = atan(1.0 / shadowRatio)
        val asrAngleDeg = r2d(asrAngleRad)
        val hAsr = calculateHourAngle(asrAngleDeg, lat, delta) ?: 1.12
        val asrLocal = fixHour(transitLocal + hAsr)

        return PrayerTimes(
            fajr = timeToDate(calendar, fajrLocal),
            sunrise = timeToDate(calendar, sunriseLocal),
            dhuhr = timeToDate(calendar, transitLocal),
            asr = timeToDate(calendar, asrLocal),
            maghrib = timeToDate(calendar, sunsetLocal),
            isha = timeToDate(calendar, ishaLocal)
        )
    }

    private fun calculateHourAngle(altitudeDeg: Double, latitude: Double, deltaRad: Double): Double? {
        val altRad = d2r(altitudeDeg)
        val latRad = d2r(latitude.coerceIn(-89.9, 89.9))
        val denom = cos(latRad) * cos(deltaRad)
        if (abs(denom) < 1e-10) return null
        val cosH = (sin(altRad) - sin(latRad) * sin(deltaRad)) / denom
        if (cosH.isNaN() || cosH < -1.0 || cosH > 1.0) return null
        val hRad = acos(cosH)
        return r2d(hRad) / 15.0
    }

    private fun timeToDate(calendar: Calendar, timeHours: Double): java.util.Date {
        val cal = calendar.clone() as Calendar
        val hours = timeHours.toInt()
        val minutesAndSecs = (timeHours - hours) * 60.0
        val minutes = minutesAndSecs.toInt()
        val seconds = ((minutesAndSecs - minutes) * 60.0).toInt()

        cal.set(Calendar.HOUR_OF_DAY, hours)
        cal.set(Calendar.MINUTE, minutes)
        cal.set(Calendar.SECOND, seconds)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.time
    }
}
