package com.tyshi00.astraltrak.data

/**
 * Repository wrapping the Room database for Astraltrak preferences.
 * Thread-safe singleton, same pattern as WorldClocks.
 */
class AstraltrakRepository(private val db: AstraltrakDatabase) {

    companion object {
        private const val PREF_LATITUDE = "latitude"
        private const val PREF_LONGITUDE = "longitude"
        private const val PREF_CITY_NAME = "city_name"
        private const val PREF_INVERT_COLORS = "invert_colors"
        private const val PREF_SHOW_MOON = "show_moon"
        private const val PREF_SHOW_SUN = "show_sun"
        private const val PREF_SHOW_GOLDEN = "show_golden"
        private const val PREF_SHOW_ECLIPSES = "show_eclipses"
        private const val PREF_SHOW_TIDES = "show_tides"
        private const val PREF_SHOW_SEASONS = "show_seasons"

        @Volatile
        private var INSTANCE: AstraltrakRepository? = null

        fun getInstance(factory: () -> AstraltrakDatabase): AstraltrakRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: AstraltrakRepository(factory()).also { INSTANCE = it }
            }
    }

    // ---- Location ----

    suspend fun getLatitude(): Double? =
        db.preferenceDao().get(PREF_LATITUDE)?.value?.toDoubleOrNull()

    suspend fun getLongitude(): Double? =
        db.preferenceDao().get(PREF_LONGITUDE)?.value?.toDoubleOrNull()

    suspend fun getCityName(): String =
        db.preferenceDao().get(PREF_CITY_NAME)?.value ?: ""

    suspend fun setLocation(lat: Double, lng: Double, city: String) {
        db.preferenceDao().set(PreferenceEntity(PREF_LATITUDE, lat.toString()))
        db.preferenceDao().set(PreferenceEntity(PREF_LONGITUDE, lng.toString()))
        db.preferenceDao().set(PreferenceEntity(PREF_CITY_NAME, city))
    }

    suspend fun hasLocation(): Boolean =
        db.preferenceDao().get(PREF_LATITUDE) != null

    // ---- Display toggles ----

    suspend fun getInvertColors(): Boolean =
        db.preferenceDao().get(PREF_INVERT_COLORS)?.value == "true"

    suspend fun setInvertColors(value: Boolean) {
        db.preferenceDao().set(PreferenceEntity(PREF_INVERT_COLORS, value.toString()))
    }

    private suspend fun getBool(key: String, default: Boolean = true): Boolean {
        val raw = db.preferenceDao().get(key)?.value ?: return default
        return raw == "true"
    }

    private suspend fun setBool(key: String, value: Boolean) {
        db.preferenceDao().set(PreferenceEntity(key, value.toString()))
    }

    suspend fun getShowMoon(): Boolean = getBool(PREF_SHOW_MOON)
    suspend fun setShowMoon(v: Boolean) = setBool(PREF_SHOW_MOON, v)

    suspend fun getShowSun(): Boolean = getBool(PREF_SHOW_SUN)
    suspend fun setShowSun(v: Boolean) = setBool(PREF_SHOW_SUN, v)

    suspend fun getShowGolden(): Boolean = getBool(PREF_SHOW_GOLDEN)
    suspend fun setShowGolden(v: Boolean) = setBool(PREF_SHOW_GOLDEN, v)

    suspend fun getShowEclipses(): Boolean = getBool(PREF_SHOW_ECLIPSES)
    suspend fun setShowEclipses(v: Boolean) = setBool(PREF_SHOW_ECLIPSES, v)

    suspend fun getShowTides(): Boolean = getBool(PREF_SHOW_TIDES)
    suspend fun setShowTides(v: Boolean) = setBool(PREF_SHOW_TIDES, v)

    suspend fun getShowSeasons(): Boolean = getBool(PREF_SHOW_SEASONS)
    suspend fun setShowSeasons(v: Boolean) = setBool(PREF_SHOW_SEASONS, v)
}
