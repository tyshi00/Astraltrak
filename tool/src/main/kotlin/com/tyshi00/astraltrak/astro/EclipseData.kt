package com.tyshi00.astraltrak.astro

/**
 * Pre-computed eclipse data through 2035.
 * Solar eclipses include central path latitude/longitude for rough visibility checks.
 * Lunar eclipses are visible from roughly half the Earth (wherever the moon is above the horizon).
 */
object EclipseData {

    enum class EclipseType(val label: String) {
        SOLAR_TOTAL("Total Solar"),
        SOLAR_ANNULAR("Annular Solar"),
        SOLAR_PARTIAL("Partial Solar"),
        SOLAR_HYBRID("Hybrid Solar"),
        LUNAR_TOTAL("Total Lunar"),
        LUNAR_PARTIAL("Partial Lunar"),
        LUNAR_PENUMBRAL("Penumbral Lunar"),
    }

    data class Eclipse(
        val year: Int,
        val month: Int,
        val day: Int,
        val type: EclipseType,
        /** Central path latitude for solar eclipses (approximate center of path). Null for lunar. */
        val centralLat: Double?,
        /** Central path longitude for solar eclipses (approximate center of path). Null for lunar. */
        val centralLng: Double?,
        /** Rough radius of visibility in degrees of latitude for solar eclipses. */
        val visibilityRadiusDeg: Double?,
    ) {
        fun dateString(): String {
            val monthName = arrayOf(
                "Jan", "Feb", "Mar", "Apr", "May", "Jun",
                "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
            )[month - 1]
            return "$monthName $day, $year"
        }
    }

    /** Check if a location might see a solar eclipse (rough check). */
    fun isNearPath(eclipse: Eclipse, userLat: Double, userLng: Double): Boolean {
        if (eclipse.centralLat == null || eclipse.centralLng == null) return true // lunar = global
        val radius = eclipse.visibilityRadiusDeg ?: 40.0
        val latDiff = kotlin.math.abs(userLat - eclipse.centralLat)
        val lngDiff = kotlin.math.abs(userLng - eclipse.centralLng).let { if (it > 180) 360 - it else it }
        // Very rough great-circle-ish check
        return latDiff < radius && lngDiff < radius * 1.5
    }

    /**
     * All eclipses 2025-2035.
     * Solar eclipse paths are approximate center points; visibility radius
     * is generous to account for partial visibility far from the central path.
     */
    val allEclipses: List<Eclipse> = listOf(
        // 2025
        Eclipse(2025, 3, 14, EclipseType.LUNAR_TOTAL, null, null, null),
        Eclipse(2025, 3, 29, EclipseType.SOLAR_PARTIAL, 65.0, -30.0, 30.0),
        Eclipse(2025, 9, 7, EclipseType.LUNAR_TOTAL, null, null, null),
        Eclipse(2025, 9, 21, EclipseType.SOLAR_PARTIAL, -60.0, 30.0, 30.0),

        // 2026
        Eclipse(2026, 2, 17, EclipseType.SOLAR_ANNULAR, -65.0, -30.0, 35.0),
        Eclipse(2026, 3, 3, EclipseType.LUNAR_TOTAL, null, null, null),
        Eclipse(2026, 8, 12, EclipseType.SOLAR_TOTAL, 65.0, 30.0, 40.0),
        Eclipse(2026, 8, 28, EclipseType.LUNAR_PARTIAL, null, null, null),

        // 2027
        Eclipse(2027, 2, 6, EclipseType.SOLAR_ANNULAR, -50.0, -70.0, 35.0),
        Eclipse(2027, 2, 20, EclipseType.LUNAR_PENUMBRAL, null, null, null),
        Eclipse(2027, 7, 18, EclipseType.LUNAR_PENUMBRAL, null, null, null),
        Eclipse(2027, 8, 2, EclipseType.SOLAR_TOTAL, 25.0, 35.0, 40.0),

        // 2028
        Eclipse(2028, 1, 12, EclipseType.LUNAR_PARTIAL, null, null, null),
        Eclipse(2028, 1, 26, EclipseType.SOLAR_ANNULAR, -5.0, -170.0, 35.0),
        Eclipse(2028, 7, 6, EclipseType.LUNAR_PARTIAL, null, null, null),
        Eclipse(2028, 7, 22, EclipseType.SOLAR_TOTAL, -25.0, 120.0, 40.0),
        Eclipse(2028, 12, 31, EclipseType.LUNAR_TOTAL, null, null, null),

        // 2029
        Eclipse(2029, 1, 14, EclipseType.SOLAR_PARTIAL, 70.0, -130.0, 25.0),
        Eclipse(2029, 6, 12, EclipseType.SOLAR_PARTIAL, 65.0, 30.0, 25.0),
        Eclipse(2029, 6, 26, EclipseType.LUNAR_TOTAL, null, null, null),
        Eclipse(2029, 7, 11, EclipseType.SOLAR_PARTIAL, -65.0, 60.0, 25.0),
        Eclipse(2029, 12, 5, EclipseType.SOLAR_PARTIAL, -70.0, -140.0, 25.0),
        Eclipse(2029, 12, 20, EclipseType.LUNAR_TOTAL, null, null, null),

        // 2030
        Eclipse(2030, 6, 1, EclipseType.SOLAR_ANNULAR, 40.0, -30.0, 35.0),
        Eclipse(2030, 6, 15, EclipseType.LUNAR_PARTIAL, null, null, null),
        Eclipse(2030, 11, 25, EclipseType.SOLAR_TOTAL, -35.0, 70.0, 40.0),
        Eclipse(2030, 12, 9, EclipseType.LUNAR_PENUMBRAL, null, null, null),

        // 2031
        Eclipse(2031, 5, 7, EclipseType.LUNAR_PENUMBRAL, null, null, null),
        Eclipse(2031, 5, 21, EclipseType.SOLAR_ANNULAR, 15.0, 75.0, 35.0),
        Eclipse(2031, 11, 14, EclipseType.SOLAR_HYBRID, 40.0, -170.0, 35.0),

        // 2032
        Eclipse(2032, 4, 25, EclipseType.LUNAR_TOTAL, null, null, null),
        Eclipse(2032, 5, 9, EclipseType.SOLAR_ANNULAR, -40.0, -140.0, 35.0),
        Eclipse(2032, 10, 18, EclipseType.LUNAR_TOTAL, null, null, null),
        Eclipse(2032, 11, 3, EclipseType.SOLAR_PARTIAL, -60.0, 30.0, 25.0),

        // 2033
        Eclipse(2033, 3, 30, EclipseType.SOLAR_TOTAL, 40.0, -170.0, 40.0),
        Eclipse(2033, 4, 14, EclipseType.LUNAR_PENUMBRAL, null, null, null),
        Eclipse(2033, 9, 23, EclipseType.SOLAR_PARTIAL, 70.0, -120.0, 25.0),
        Eclipse(2033, 10, 8, EclipseType.LUNAR_PENUMBRAL, null, null, null),

        // 2034
        Eclipse(2034, 3, 20, EclipseType.SOLAR_TOTAL, 25.0, 20.0, 40.0),
        Eclipse(2034, 4, 3, EclipseType.LUNAR_PENUMBRAL, null, null, null),
        Eclipse(2034, 9, 12, EclipseType.SOLAR_ANNULAR, -15.0, -140.0, 35.0),
        Eclipse(2034, 9, 28, EclipseType.LUNAR_TOTAL, null, null, null),

        // 2035
        Eclipse(2035, 3, 9, EclipseType.SOLAR_ANNULAR, -20.0, 130.0, 35.0),
        Eclipse(2035, 3, 22, EclipseType.LUNAR_PENUMBRAL, null, null, null),
        Eclipse(2035, 9, 2, EclipseType.SOLAR_TOTAL, 35.0, 60.0, 40.0),
        Eclipse(2035, 9, 16, EclipseType.LUNAR_PENUMBRAL, null, null, null),
    )

    /** Get upcoming eclipses from a given date. */
    fun upcoming(cal: java.util.Calendar, limit: Int = 6): List<Eclipse> {
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return allEclipses.filter { e ->
            e.year > year ||
                (e.year == year && e.month > month) ||
                (e.year == year && e.month == month && e.day >= day)
        }.take(limit)
    }

    /** Get upcoming eclipses visible from a given location. */
    fun upcomingNear(
        cal: java.util.Calendar,
        lat: Double,
        lng: Double,
        limit: Int = 6,
    ): List<Eclipse> {
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return allEclipses.filter { e ->
            val isFuture = e.year > year ||
                (e.year == year && e.month > month) ||
                (e.year == year && e.month == month && e.day >= day)
            isFuture && isNearPath(e, lat, lng)
        }.take(limit)
    }
}
