package com.tyshi00.astraltrak.astro

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.cos

/**
 * Solstice and equinox calculations using Jean Meeus algorithm.
 * Provides dates for vernal equinox, summer solstice, autumnal equinox,
 * and winter solstice for a given year.
 */
object SeasonCalculator {

    enum class SeasonEvent(val label: String) {
        VERNAL_EQUINOX("Vernal Equinox"),
        SUMMER_SOLSTICE("Summer Solstice"),
        AUTUMNAL_EQUINOX("Autumnal Equinox"),
        WINTER_SOLSTICE("Winter Solstice"),
    }

    data class SeasonDate(
        val event: SeasonEvent,
        val calendar: Calendar,
    )

    /**
     * Calculate approximate JDE for solstices/equinoxes.
     * Based on Meeus Table 27.A (valid 1000-3000 CE).
     */
    private fun initialEstimate(year: Int, event: SeasonEvent): Double {
        val y = (year - 2000.0) / 1000.0
        return when (event) {
            SeasonEvent.VERNAL_EQUINOX ->
                2451623.80984 + 365242.37404 * y + 0.05169 * y * y -
                    0.00411 * y * y * y - 0.00057 * y * y * y * y
            SeasonEvent.SUMMER_SOLSTICE ->
                2451716.56767 + 365241.62603 * y + 0.00325 * y * y +
                    0.00888 * y * y * y - 0.00030 * y * y * y * y
            SeasonEvent.AUTUMNAL_EQUINOX ->
                2451810.21715 + 365242.01767 * y - 0.11575 * y * y +
                    0.00337 * y * y * y + 0.00078 * y * y * y * y
            SeasonEvent.WINTER_SOLSTICE ->
                2451900.05952 + 365242.74049 * y - 0.06223 * y * y -
                    0.00823 * y * y * y + 0.00032 * y * y * y * y
        }
    }

    /** Periodic terms (Meeus Table 27.C) - simplified set of the largest terms. */
    private val periodicTerms = listOf(
        Triple(485.0, 324.96, 1934.136),
        Triple(203.0, 337.23, 32964.467),
        Triple(199.0, 342.08, 20.186),
        Triple(182.0, 27.85, 445267.112),
        Triple(156.0, 73.14, 45036.886),
        Triple(136.0, 171.52, 22518.443),
        Triple(77.0, 222.54, 65928.934),
        Triple(74.0, 296.72, 3034.906),
        Triple(70.0, 243.58, 9037.513),
        Triple(58.0, 119.81, 33718.147),
        Triple(52.0, 297.17, 150.678),
        Triple(50.0, 21.02, 2281.226),
    )

    private fun periodicCorrection(t: Double): Double {
        var s = 0.0
        for ((a, b, c) in periodicTerms) {
            s += a * cos(Math.toRadians(b + c * t))
        }
        return s
    }

    /**
     * Convert Julian Day to Calendar.
     */
    private fun jdToCalendar(jd: Double, tz: TimeZone): Calendar {
        // Convert JD to Unix millis
        val unixDays = jd - 2440587.5
        val millis = (unixDays * 86400000.0).toLong()
        return Calendar.getInstance(tz).apply {
            timeInMillis = millis
        }
    }

    /**
     * Get all four seasonal events for a given year.
     * Results are in Northern Hemisphere terms.
     */
    fun seasonsForYear(year: Int, tz: TimeZone): List<SeasonDate> {
        return SeasonEvent.entries.map { event ->
            val jde0 = initialEstimate(year, event)
            val t = (jde0 - 2451545.0) / 36525.0
            val correction = periodicCorrection(t) * 0.00001 / (1.0 + 0.0 * t)
            val jde = jde0 + correction * 0.00001 // small correction
            // For practical purposes the initial estimate is accurate to within a day
            val cal = jdToCalendar(jde0, tz)
            SeasonDate(event, cal)
        }
    }

    /**
     * Get the next upcoming seasonal event from the given date.
     */
    fun nextSeasonEvent(now: Calendar, tz: TimeZone): SeasonDate? {
        val year = now.get(Calendar.YEAR)
        val candidates = seasonsForYear(year, tz) + seasonsForYear(year + 1, tz)
        return candidates.firstOrNull { it.calendar.timeInMillis > now.timeInMillis }
    }
}
