package com.tyshi00.astraltrak.astro

import java.util.Calendar
import java.util.TimeZone

/**
 * Moon phase calculator using the synodic cycle (29.53059 days).
 * Reference new moon: Jan 6, 2000 18:14 UTC (known new moon).
 */
object MoonCalculator {

    /** Average synodic month in days. */
    const val SYNODIC_MONTH = 29.53058868

    /** Reference new moon: 2000-01-06 18:14 UTC as Julian Day. */
    private const val KNOWN_NEW_MOON_JD = 2451550.2597

    enum class Phase(val label: String, val emoji: String) {
        NEW_MOON("New Moon", "\u25CF"),            // filled circle (appears dark)
        WAXING_CRESCENT("Waxing Crescent", "\u25D1"),
        FIRST_QUARTER("First Quarter", "\u25D1"),
        WAXING_GIBBOUS("Waxing Gibbous", "\u25D1"),
        FULL_MOON("Full Moon", "\u25CB"),            // open circle
        WANING_GIBBOUS("Waning Gibbous", "\u25D0"),
        LAST_QUARTER("Last Quarter", "\u25D0"),
        WANING_CRESCENT("Waning Crescent", "\u25D0"),
    }

    /**
     * Moon age in days (0 = new moon, ~14.76 = full moon).
     */
    fun moonAge(cal: Calendar): Double {
        val jd = SolarCalculator.julianDay(cal)
        val daysSinceNew = jd - KNOWN_NEW_MOON_JD
        val age = daysSinceNew % SYNODIC_MONTH
        return if (age < 0) age + SYNODIC_MONTH else age
    }

    /**
     * Illumination fraction (0.0 = new moon, 1.0 = full moon).
     */
    fun illumination(age: Double): Double {
        // Simple cosine approximation
        return (1.0 - kotlin.math.cos(2.0 * Math.PI * age / SYNODIC_MONTH)) / 2.0
    }

    /**
     * Current moon phase from age in days.
     */
    fun phase(age: Double): Phase {
        val fraction = age / SYNODIC_MONTH
        return when {
            fraction < 0.0625 -> Phase.NEW_MOON
            fraction < 0.1875 -> Phase.WAXING_CRESCENT
            fraction < 0.3125 -> Phase.FIRST_QUARTER
            fraction < 0.4375 -> Phase.WAXING_GIBBOUS
            fraction < 0.5625 -> Phase.FULL_MOON
            fraction < 0.6875 -> Phase.WANING_GIBBOUS
            fraction < 0.8125 -> Phase.LAST_QUARTER
            fraction < 0.9375 -> Phase.WANING_CRESCENT
            else -> Phase.NEW_MOON
        }
    }

    data class UpcomingMoonEvent(
        val phase: Phase,
        val daysUntil: Double,
        val calendar: Calendar,
    )

    /**
     * Find the next new moon and full moon from the given date.
     */
    fun upcomingEvents(cal: Calendar, tz: TimeZone): List<UpcomingMoonEvent> {
        val age = moonAge(cal)
        val events = mutableListOf<UpcomingMoonEvent>()

        // Days until next new moon (age 0)
        val daysToNew = SYNODIC_MONTH - age
        val newMoonCal = (cal.clone() as Calendar).apply {
            timeInMillis += (daysToNew * 24 * 60 * 60 * 1000).toLong()
            timeZone = tz
        }
        events.add(UpcomingMoonEvent(Phase.NEW_MOON, daysToNew, newMoonCal))

        // Days until next full moon (age ~14.76)
        val halfCycle = SYNODIC_MONTH / 2.0
        val daysToFull = if (age < halfCycle) halfCycle - age else SYNODIC_MONTH - age + halfCycle
        val fullMoonCal = (cal.clone() as Calendar).apply {
            timeInMillis += (daysToFull * 24 * 60 * 60 * 1000).toLong()
            timeZone = tz
        }
        events.add(UpcomingMoonEvent(Phase.FULL_MOON, daysToFull, fullMoonCal))

        // Days until first quarter (age ~7.38)
        val quarterCycle = SYNODIC_MONTH / 4.0
        val daysToFirstQ = if (age < quarterCycle) quarterCycle - age else SYNODIC_MONTH - age + quarterCycle
        val firstQCal = (cal.clone() as Calendar).apply {
            timeInMillis += (daysToFirstQ * 24 * 60 * 60 * 1000).toLong()
            timeZone = tz
        }
        events.add(UpcomingMoonEvent(Phase.FIRST_QUARTER, daysToFirstQ, firstQCal))

        // Days until last quarter (age ~22.15)
        val threeQuarterCycle = SYNODIC_MONTH * 3.0 / 4.0
        val daysToLastQ = if (age < threeQuarterCycle) threeQuarterCycle - age else SYNODIC_MONTH - age + threeQuarterCycle
        val lastQCal = (cal.clone() as Calendar).apply {
            timeInMillis += (daysToLastQ * 24 * 60 * 60 * 1000).toLong()
            timeZone = tz
        }
        events.add(UpcomingMoonEvent(Phase.LAST_QUARTER, daysToLastQ, lastQCal))

        return events.sortedBy { it.daysUntil }
    }
}
