package com.tyshi00.astraltrak.astro

import java.util.Calendar

/**
 * Basic offline tide estimation from lunar position.
 * High tides occur roughly when the moon is at its highest point (transit)
 * and 12h25m later (anti-transit). This gives a general pattern, not
 * station-accurate predictions.
 */
object TideCalculator {

    data class TideEstimate(
        val highTide1: String,
        val highTide2: String,
        val lowTide1: String,
        val lowTide2: String,
        val isOfflineEstimate: Boolean,
    )

    /**
     * Estimate tide times based on lunar transit.
     * High tides lag behind the moon's transit by about 0-2 hours depending
     * on local geography ("lunitidal interval"). We use 0 lag for the estimate
     * since we don't know the local interval.
     */
    fun estimateTides(cal: Calendar): TideEstimate {
        val moonAge = MoonCalculator.moonAge(cal)
        // Moon transits roughly every 24h50m, so the transit time shifts daily.
        // Age 0 (new moon) = moon transits at roughly solar noon.
        // Each day of age shifts transit later by ~50 minutes.
        val transitShiftMinutes = moonAge * 50.0

        // First high tide: around lunar transit
        val highTide1Minutes = (12.0 * 60.0 + transitShiftMinutes) % (24.0 * 60.0)
        // Second high tide: ~12h 25m later
        val highTide2Minutes = (highTide1Minutes + 12.0 * 60.0 + 25.0) % (24.0 * 60.0)

        // Low tides: roughly 6h 12m after each high tide
        val lowTide1Minutes = (highTide1Minutes + 6.0 * 60.0 + 12.0) % (24.0 * 60.0)
        val lowTide2Minutes = (highTide2Minutes + 6.0 * 60.0 + 12.0) % (24.0 * 60.0)

        return TideEstimate(
            highTide1 = SolarCalculator.formatMinutes(highTide1Minutes),
            highTide2 = SolarCalculator.formatMinutes(highTide2Minutes),
            lowTide1 = SolarCalculator.formatMinutes(lowTide1Minutes),
            lowTide2 = SolarCalculator.formatMinutes(lowTide2Minutes),
            isOfflineEstimate = true,
        )
    }
}
