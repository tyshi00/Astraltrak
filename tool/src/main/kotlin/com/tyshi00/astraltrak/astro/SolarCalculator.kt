package com.tyshi00.astraltrak.astro

import java.util.Calendar
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * NOAA Solar Calculator based on Jean Meeus "Astronomical Algorithms".
 * Accurate within 1-2 minutes globally for sunrise/sunset.
 */
object SolarCalculator {

    private fun rad(deg: Double) = Math.toRadians(deg)
    private fun deg(rad: Double) = Math.toDegrees(rad)

    /** Julian Day Number from a Calendar instance. */
    fun julianDay(cal: Calendar): Double {
        var y = cal.get(Calendar.YEAR)
        var m = cal.get(Calendar.MONTH) + 1 // Calendar.MONTH is 0-based
        val d = cal.get(Calendar.DAY_OF_MONTH)
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
    }

    /** Julian Century from J2000.0. */
    fun julianCentury(jd: Double): Double = (jd - 2451545.0) / 36525.0

    /** Geometric mean longitude of the sun (degrees). */
    private fun sunGeomMeanLong(t: Double): Double {
        var l0 = 280.46646 + t * (36000.76983 + 0.0003032 * t)
        l0 %= 360.0
        if (l0 < 0) l0 += 360.0
        return l0
    }

    /** Geometric mean anomaly of the sun (degrees). */
    private fun sunGeomMeanAnomaly(t: Double): Double =
        357.52911 + t * (35999.05029 - 0.0001537 * t)

    /** Eccentricity of Earth's orbit. */
    private fun eccentricityEarthOrbit(t: Double): Double =
        0.016708634 - t * (0.000042037 + 0.0000001267 * t)

    /** Sun's equation of center (degrees). */
    private fun sunEqOfCenter(t: Double): Double {
        val m = rad(sunGeomMeanAnomaly(t))
        return sin(m) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(2 * m) * (0.019993 - 0.000101 * t) +
            sin(3 * m) * 0.000289
    }

    /** Sun's true longitude (degrees). */
    private fun sunTrueLong(t: Double): Double =
        sunGeomMeanLong(t) + sunEqOfCenter(t)

    /** Sun's apparent longitude (degrees). */
    private fun sunApparentLong(t: Double): Double {
        val omega = 125.04 - 1934.136 * t
        return sunTrueLong(t) - 0.00569 - 0.00478 * sin(rad(omega))
    }

    /** Mean obliquity of the ecliptic (degrees). */
    private fun meanObliquityOfEcliptic(t: Double): Double =
        23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0

    /** Corrected obliquity (degrees). */
    private fun obliquityCorrection(t: Double): Double {
        val omega = 125.04 - 1934.136 * t
        return meanObliquityOfEcliptic(t) + 0.00256 * cos(rad(omega))
    }

    /** Solar declination (degrees). */
    fun solarDeclination(t: Double): Double {
        val e = rad(obliquityCorrection(t))
        val lambda = rad(sunApparentLong(t))
        return deg(asin(sin(e) * sin(lambda)))
    }

    /** Equation of time (minutes). */
    fun equationOfTime(t: Double): Double {
        val e = eccentricityEarthOrbit(t)
        val l0 = rad(sunGeomMeanLong(t))
        val m = rad(sunGeomMeanAnomaly(t))
        val obliq = rad(obliquityCorrection(t))
        val y = tan(obliq / 2.0)
        val yy = y * y

        val eot = yy * sin(2 * l0) -
            2 * e * sin(m) +
            4 * e * yy * sin(m) * cos(2 * l0) -
            0.5 * yy * yy * sin(4 * l0) -
            1.25 * e * e * sin(2 * m)

        return deg(eot) * 4.0 // convert to minutes
    }

    /**
     * Hour angle for a given solar zenith angle (degrees).
     * Returns NaN if the sun never reaches that zenith (polar day/night).
     */
    fun hourAngle(lat: Double, declination: Double, zenith: Double): Double {
        val latRad = rad(lat)
        val decRad = rad(declination)
        val cosHA = (cos(rad(zenith)) / (cos(latRad) * cos(decRad))) - tan(latRad) * tan(decRad)
        if (cosHA > 1.0 || cosHA < -1.0) return Double.NaN
        return deg(acos(cosHA))
    }

    /**
     * Solar elevation angle at a specific time (degrees above horizon).
     * Positive = above horizon.
     */
    fun solarElevation(lat: Double, lng: Double, cal: Calendar): Double {
        val jd = julianDay(cal)
        val t = julianCentury(jd)
        val eot = equationOfTime(t)
        val decl = solarDeclination(t)

        val offsetHours = cal.timeZone.getOffset(cal.timeInMillis) / 3600000.0
        val hour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0 + cal.get(Calendar.SECOND) / 3600.0
        val solarTimeFix = eot + 4.0 * lng - 60.0 * offsetHours
        val trueSolarTime = (hour * 60.0 + solarTimeFix) % 1440.0

        var hourAngle = trueSolarTime / 4.0 - 180.0
        if (hourAngle < -180.0) hourAngle += 360.0

        val latRad = rad(lat)
        val declRad = rad(decl)
        val haRad = rad(hourAngle)

        val sinElev = sin(latRad) * sin(declRad) + cos(latRad) * cos(declRad) * cos(haRad)
        return deg(asin(sinElev))
    }

    data class SunTimes(
        val sunriseMinutes: Double,  // minutes from midnight UTC
        val sunsetMinutes: Double,
        val solarNoonMinutes: Double,
    ) {
        val hasSunrise: Boolean get() = !sunriseMinutes.isNaN()
    }

    /**
     * Calculate sunrise, sunset, and solar noon for a given date and location.
     * @param zenith Standard zenith for sunrise/sunset is 90.833 (includes refraction).
     */
    fun calculate(
        lat: Double,
        lng: Double,
        cal: Calendar,
        zenith: Double = 90.833,
    ): SunTimes {
        val jd = julianDay(cal)
        val t = julianCentury(jd)
        val eot = equationOfTime(t)
        val decl = solarDeclination(t)

        val ha = hourAngle(lat, decl, zenith)

        val offsetMinutes = cal.timeZone.getOffset(cal.timeInMillis) / 60000.0

        // Solar noon in local minutes
        val solarNoon = (720.0 - 4.0 * lng - eot + offsetMinutes) // minutes from midnight

        val sunrise = solarNoon - ha * 4.0
        val sunset = solarNoon + ha * 4.0

        return SunTimes(
            sunriseMinutes = sunrise,
            sunsetMinutes = sunset,
            solarNoonMinutes = solarNoon,
        )
    }

    /** Format minutes-from-midnight as "H:MM AM/PM". */
    fun formatMinutes(minutes: Double): String {
        if (minutes.isNaN()) return "--:--"
        val totalMin = ((minutes % 1440.0) + 1440.0) % 1440.0
        val h = (totalMin / 60.0).toInt()
        val m = (totalMin % 60.0).toInt()
        val ampm = if (h < 12) "AM" else "PM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "$h12:${m.toString().padStart(2, '0')} $ampm"
    }

    data class GoldenHour(
        val morningStart: Double, // minutes from midnight
        val morningEnd: Double,
        val eveningStart: Double,
        val eveningEnd: Double,
    )

    /**
     * Golden hour: sun between 0 and 6 degrees above the horizon.
     * Morning golden hour is after sunrise, evening is before sunset.
     */
    fun goldenHour(lat: Double, lng: Double, cal: Calendar): GoldenHour {
        // Sun at 0 degrees = standard sunrise/sunset (90.833 zenith with refraction)
        val atHorizon = calculate(lat, lng, cal, zenith = 90.833)
        // Sun at 6 degrees above horizon = zenith 90 - 6 = 84
        val at6deg = calculate(lat, lng, cal, zenith = 84.0)

        return GoldenHour(
            morningStart = atHorizon.sunriseMinutes,
            morningEnd = at6deg.sunriseMinutes,
            eveningStart = at6deg.sunsetMinutes,
            eveningEnd = atHorizon.sunsetMinutes,
        )
    }
}
