package com.tyshi00.astraltrak.ui

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.buildDatabase
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.tyshi00.astraltrak.astro.EclipseData
import com.tyshi00.astraltrak.astro.MoonCalculator
import com.tyshi00.astraltrak.astro.NoaaStations
import com.tyshi00.astraltrak.astro.NoaaTidesApi
import com.tyshi00.astraltrak.astro.SeasonCalculator
import com.tyshi00.astraltrak.astro.SolarCalculator
import com.tyshi00.astraltrak.astro.TideCalculator
import com.tyshi00.astraltrak.data.AstraltrakDatabase
import com.tyshi00.astraltrak.data.AstraltrakRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private const val TAG = "Astraltrak"

// ---- State ----

data class HomeState(
    val cityName: String = "Set location",
    val hasLocation: Boolean = false,

    // Moon
    val showMoon: Boolean = true,
    val moonPhase: String = "",
    val moonIllumination: String = "",
    val moonAge: Double = 0.0,
    val upcomingMoonEvents: List<String> = emptyList(),

    // Sun
    val showSun: Boolean = true,
    val sunrise: String = "--:--",
    val sunset: String = "--:--",
    val solarNoon: String = "--:--",
    val dayLength: String = "",

    // Golden hour
    val showGolden: Boolean = true,
    val goldenMorning: String = "",
    val goldenEvening: String = "",

    // Eclipses
    val showEclipses: Boolean = true,
    val upcomingEclipses: List<String> = emptyList(),

    // Tides
    val showTides: Boolean = false,
    val tideLines: List<String> = emptyList(),
    val tideNote: String = "",
    val tideStationName: String = "",

    // Seasons
    val showSeasons: Boolean = true,
    val seasonEvents: List<String> = emptyList(),
    val nextSeason: String = "",

    // Time
    val currentDate: String = "",
    val currentTime: String = "",
)

// ---- ViewModel ----

class HomeViewModel(private val repo: AstraltrakRepository) : LightViewModel<Unit>() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    private var tickJob: Job? = null
    private val tidesApi = NoaaTidesApi()

    // Cache API tide results so we don't re-fetch every minute.
    // Invalidated when the date or location changes.
    private var cachedTideDate: String? = null
    private var cachedTideLat: Double? = null
    private var cachedTideLines: List<String>? = null
    private var cachedTideNote: String? = null
    private var cachedTideStation: String? = null

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        super.onScreenShow(screen)
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.getInvertColors()) LightThemeController.setLightTheme() else LightThemeController.setDarkTheme()
        }
        startTicking()
    }

    override fun onScreenHide(screen: SimpleLightScreen<Unit>) {
        super.onScreenHide(screen)
        tickJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        tidesApi.close()
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                refresh()
                delay(60_000L) // refresh every minute
            }
        }
    }

    private suspend fun refresh() {
        val tz = TimeZone.getDefault()
        val now = Calendar.getInstance(tz)

        val lat = repo.getLatitude()
        val lng = repo.getLongitude()
        val city = repo.getCityName()
        val hasLoc = repo.hasLocation()

        val showMoon = repo.getShowMoon()
        val showSun = repo.getShowSun()
        val showGolden = repo.getShowGolden()
        val showEclipses = repo.getShowEclipses()
        val showTides = repo.getShowTides()
        val showSeasons = repo.getShowSeasons()

        val dateFmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
        dateFmt.timeZone = tz
        val timeFmt = SimpleDateFormat("h:mm a", Locale.US)
        timeFmt.timeZone = tz
        val dateKey = SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = tz }.format(now.time)

        // Moon -- not location-dependent
        val moonAge = MoonCalculator.moonAge(now)
        val phase = MoonCalculator.phase(moonAge)
        val illum = MoonCalculator.illumination(moonAge)
        val moonEvents = MoonCalculator.upcomingEvents(now, tz).take(4).map { event ->
            val eventDate = SimpleDateFormat("MMM d", Locale.US).apply { timeZone = tz }
            val daysText = if (event.daysUntil < 1.0) "today" else "in ${event.daysUntil.toInt()}d"
            "${event.phase.label}: ${eventDate.format(event.calendar.time)} ($daysText)"
        }

        // Sun -- requires location
        val sunrise: String
        val sunset: String
        val solarNoon: String
        val dayLenMin: String
        val goldenMorning: String
        val goldenEvening: String

        if (hasLoc && lat != null && lng != null) {
            val sunTimes = SolarCalculator.calculate(lat, lng, now)
            sunrise = SolarCalculator.formatMinutes(sunTimes.sunriseMinutes)
            sunset = SolarCalculator.formatMinutes(sunTimes.sunsetMinutes)
            solarNoon = SolarCalculator.formatMinutes(sunTimes.solarNoonMinutes)
            dayLenMin = if (sunTimes.hasSunrise) {
                val len = sunTimes.sunsetMinutes - sunTimes.sunriseMinutes
                val h = (len / 60).toInt()
                val m = (len % 60).toInt()
                "${h}h ${m}m"
            } else ""

            val golden = SolarCalculator.goldenHour(lat, lng, now)
            goldenMorning = if (!golden.morningStart.isNaN() && !golden.morningEnd.isNaN()) {
                "${SolarCalculator.formatMinutes(golden.morningStart)} - ${SolarCalculator.formatMinutes(golden.morningEnd)}"
            } else "--"
            goldenEvening = if (!golden.eveningStart.isNaN() && !golden.eveningEnd.isNaN()) {
                "${SolarCalculator.formatMinutes(golden.eveningStart)} - ${SolarCalculator.formatMinutes(golden.eveningEnd)}"
            } else "--"
        } else {
            sunrise = "Set location"
            sunset = "Set location"
            solarNoon = "--"
            dayLenMin = ""
            goldenMorning = "Set location"
            goldenEvening = "Set location"
        }

        // Eclipses -- location optional (filters if available)
        val eclipses = if (hasLoc && lat != null && lng != null) {
            EclipseData.upcomingNear(now, lat, lng, limit = 4)
        } else {
            EclipseData.upcoming(now, limit = 4)
        }
        val eclipseStrings = eclipses.map { e ->
            "${e.type.label}: ${e.dateString()}"
        }

        // Tides -- requires location
        val tideLines: List<String>
        val tideNote: String
        val tideStation: String

        if (showTides && hasLoc && lat != null && lng != null) {
            val tideResult = fetchTidesHybrid(lat, lng, now, dateKey)
            tideLines = tideResult.first
            tideNote = tideResult.second
            tideStation = tideResult.third
        } else if (showTides) {
            tideLines = emptyList()
            tideNote = "Set location for tide data"
            tideStation = ""
        } else {
            tideLines = emptyList()
            tideNote = ""
            tideStation = ""
        }

        // Seasons -- not location-dependent
        val year = now.get(Calendar.YEAR)
        val seasons = SeasonCalculator.seasonsForYear(year, tz)
        val nextSeason = SeasonCalculator.nextSeasonEvent(now, tz)
        val seasonDateFmt = SimpleDateFormat("MMM d", Locale.US).apply { timeZone = tz }
        val seasonStrings = seasons.map { s ->
            "${s.event.label}: ${seasonDateFmt.format(s.calendar.time)}"
        }

        _state.value = HomeState(
            cityName = if (hasLoc) city else "Set location in settings",
            hasLocation = hasLoc,
            showMoon = showMoon,
            moonPhase = phase.label,
            moonIllumination = "${(illum * 100).toInt()}% illuminated",
            moonAge = moonAge,
            upcomingMoonEvents = moonEvents,
            showSun = showSun,
            sunrise = sunrise,
            sunset = sunset,
            solarNoon = solarNoon,
            dayLength = dayLenMin,
            showGolden = showGolden,
            goldenMorning = goldenMorning,
            goldenEvening = goldenEvening,
            showEclipses = showEclipses,
            upcomingEclipses = eclipseStrings,
            showTides = showTides,
            tideLines = tideLines,
            tideNote = tideNote,
            tideStationName = tideStation,
            showSeasons = showSeasons,
            seasonEvents = seasonStrings,
            nextSeason = nextSeason?.let {
                val daysUntil = ((it.calendar.timeInMillis - now.timeInMillis) / 86400000.0).toInt()
                "Next: ${it.event.label} in ${daysUntil}d"
            } ?: "",
            currentDate = dateFmt.format(now.time),
            currentTime = timeFmt.format(now.time),
        )
    }

    /**
     * Hybrid tide fetch:
     * 1. Check if a NOAA station is near the user's location
     * 2. If yes, try the API (with caching for the current date)
     * 3. If API fails or no nearby station, fall back to offline lunar estimate
     *
     * Returns Triple(lines, note, stationName)
     */
    private suspend fun fetchTidesHybrid(
        lat: Double,
        lng: Double,
        now: Calendar,
        dateKey: String,
    ): Triple<List<String>, String, String> {
        // Check cache first
        if (cachedTideDate == dateKey && cachedTideLat == lat && cachedTideLines != null) {
            return Triple(cachedTideLines!!, cachedTideNote ?: "", cachedTideStation ?: "")
        }

        // Try NOAA API
        val nearestStation = NoaaStations.findNearest(lat, lng)
        if (nearestStation != null) {
            Log.d(TAG, "Nearest NOAA station: ${nearestStation.name} (${nearestStation.id})")
            val apiResult = tidesApi.fetchPredictions(nearestStation.id, nearestStation.name, now)
            apiResult.onSuccess { result ->
                val lines = result.predictions.map { p ->
                    val label = if (p.isHigh) "High" else "Low"
                    "$label: ${p.time} (${p.height})"
                }
                val note = "NOAA station data"
                val station = result.stationName

                // Cache it
                cachedTideDate = dateKey
                cachedTideLat = lat
                cachedTideLines = lines
                cachedTideNote = note
                cachedTideStation = station

                return Triple(lines, note, station)
            }
            apiResult.onFailure { error ->
                Log.w(TAG, "NOAA API failed, falling back to offline: ${error.message}")
            }
        }

        // Offline fallback
        val tides = TideCalculator.estimateTides(now)
        val lines = listOf(
            "High: ${tides.highTide1}, ${tides.highTide2}",
            "Low: ${tides.lowTide1}, ${tides.lowTide2}",
        )
        val note = if (nearestStation != null) {
            "Offline estimate (API unavailable)"
        } else {
            "Offline estimate (no nearby NOAA station)"
        }

        cachedTideDate = dateKey
        cachedTideLat = lat
        cachedTideLines = lines
        cachedTideNote = note
        cachedTideStation = ""

        return Triple(lines, note, "")
    }
}

// ---- Screen ----

@InitialScreen
class HomeScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, HomeViewModel>(sealedActivity) {

    private val repo = AstraltrakRepository.getInstance {
        lightContext.buildDatabase(AstraltrakDatabase::class.java, "astraltrak.db")
    }

    override val viewModelClass: Class<HomeViewModel>
        get() = HomeViewModel::class.java

    override fun createViewModel() = HomeViewModel(repo)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                LightTopBar(
                    center = LightTopBarCenter.Text("Astraltrak"),
                    modifier = Modifier.padding(bottom = 0.5f.gridUnitsAsDp()),
                )

                LightScrollView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 1f.gridUnitsAsDp()),
                ) {
                    // Date + location header
                    LightText(
                        text = state.currentDate,
                        variant = LightTextVariant.Detail,
                        lighten = true,
                        align = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LightText(
                        text = state.cityName,
                        variant = LightTextVariant.Fine,
                        lighten = true,
                        align = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 1f.gridUnitsAsDp()),
                    )

                    // Moon section
                    if (state.showMoon) {
                        SectionHeader("Moon")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 0.5f.gridUnitsAsDp()),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MoonPhaseGraphic(
                                age = state.moonAge,
                                contentColor = LightThemeTokens.colors.content,
                                backgroundColor = LightThemeTokens.colors.background,
                                sizeDp = 56f,
                            )
                            Column(modifier = Modifier.padding(start = 0.75f.gridUnitsAsDp())) {
                                LightText(text = state.moonPhase, variant = LightTextVariant.Copy)
                                LightText(text = state.moonIllumination, variant = LightTextVariant.Fine, lighten = true)
                            }
                        }
                        state.upcomingMoonEvents.forEach { event ->
                            LightText(
                                text = event,
                                variant = LightTextVariant.Fine,
                                lighten = true,
                                modifier = Modifier.padding(bottom = 0.15f.gridUnitsAsDp()),
                            )
                        }
                        SectionSpacer()
                    }

                    // Sun section
                    if (state.showSun) {
                        SectionHeader("Sun")
                        DataRow("Sunrise", state.sunrise)
                        DataRow("Sunset", state.sunset)
                        DataRow("Solar noon", state.solarNoon)
                        if (state.dayLength.isNotEmpty()) {
                            DataRow("Day length", state.dayLength)
                        }
                        SectionSpacer()
                    }

                    // Golden hour section
                    if (state.showGolden) {
                        SectionHeader("Golden Hour")
                        DataRow("Morning", state.goldenMorning)
                        DataRow("Evening", state.goldenEvening)
                        SectionSpacer()
                    }

                    // Seasons section
                    if (state.showSeasons) {
                        SectionHeader("Solstices + Equinoxes")
                        state.seasonEvents.forEach { event ->
                            LightText(
                                text = event,
                                variant = LightTextVariant.Fine,
                                modifier = Modifier.padding(bottom = 0.15f.gridUnitsAsDp()),
                            )
                        }
                        if (state.nextSeason.isNotEmpty()) {
                            LightText(
                                text = state.nextSeason,
                                variant = LightTextVariant.Fine,
                                lighten = true,
                                modifier = Modifier.padding(top = 0.25f.gridUnitsAsDp()),
                            )
                        }
                        SectionSpacer()
                    }

                    // Eclipses section
                    if (state.showEclipses) {
                        SectionHeader("Upcoming Eclipses")
                        if (state.upcomingEclipses.isEmpty()) {
                            LightText(
                                text = "No upcoming eclipses in database",
                                variant = LightTextVariant.Fine,
                                lighten = true,
                            )
                        } else {
                            state.upcomingEclipses.forEach { eclipse ->
                                LightText(
                                    text = eclipse,
                                    variant = LightTextVariant.Fine,
                                    modifier = Modifier.padding(bottom = 0.15f.gridUnitsAsDp()),
                                )
                            }
                        }
                        if (state.hasLocation) {
                            LightText(
                                text = "Filtered for your location",
                                variant = LightTextVariant.Fine,
                                lighten = true,
                                modifier = Modifier.padding(top = 0.15f.gridUnitsAsDp()),
                            )
                        }
                        SectionSpacer()
                    }

                    // Tides section
                    if (state.showTides) {
                        SectionHeader("Tides")
                        if (state.tideStationName.isNotEmpty()) {
                            LightText(
                                text = state.tideStationName,
                                variant = LightTextVariant.Detail,
                                lighten = true,
                                modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
                            )
                        }
                        if (state.tideLines.isEmpty()) {
                            LightText(
                                text = "Loading tide data...",
                                variant = LightTextVariant.Fine,
                                lighten = true,
                            )
                        } else {
                            state.tideLines.forEach { line ->
                                LightText(
                                    text = line,
                                    variant = LightTextVariant.Fine,
                                    modifier = Modifier.padding(bottom = 0.15f.gridUnitsAsDp()),
                                )
                            }
                        }
                        LightText(
                            text = state.tideNote,
                            variant = LightTextVariant.Fine,
                            lighten = true,
                            modifier = Modifier.padding(top = 0.25f.gridUnitsAsDp()),
                        )
                        SectionSpacer()
                    }

                    // Bottom padding
                    Spacer(modifier = Modifier.height(1f.gridUnitsAsDp()))
                }

                val haptic = rememberHaptic()

                LightBottomBar(
                    items = listOf(
                        LightBarButton.LightIcon(
                            icon = LightIcons.SETTINGS,
                            onClick = {
                                haptic()
                                navigateTo(screenFactory = { SettingsScreen(it, repo) })
                            },
                            contentDescription = "Settings",
                        ),
                        null,
                    ),
                )
            }
        }
    }
}

// ---- Shared composables ----

@Composable
fun SectionHeader(title: String) {
    LightText(
        text = title,
        variant = LightTextVariant.Subheading,
        modifier = Modifier.padding(bottom = 0.4f.gridUnitsAsDp()),
    )
}

@Composable
fun DataRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 0.2f.gridUnitsAsDp()),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        LightText(text = label, variant = LightTextVariant.Fine, lighten = true)
        LightText(text = value, variant = LightTextVariant.Fine)
    }
}

@Composable
fun SectionSpacer() {
    Spacer(modifier = Modifier.height(0.75f.gridUnitsAsDp()))
}
