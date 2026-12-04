package com.tyshi00.astraltrak.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcon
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
import com.thelightphone.sdk.ui.lightClickable
import com.tyshi00.astraltrak.data.AstraltrakRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ---- State ----

data class SettingsState(
    val cityName: String = "Not set",
    val invertColors: Boolean = false,
    val showMoon: Boolean = true,
    val showSun: Boolean = true,
    val showGolden: Boolean = true,
    val showEclipses: Boolean = true,
    val showTides: Boolean = false,
    val showSeasons: Boolean = true,
)

// ---- ViewModel ----

class SettingsViewModel(private val repo: AstraltrakRepository) : LightViewModel<Unit>() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    override fun onScreenShow(screen: SimpleLightScreen<Unit>) {
        super.onScreenShow(screen)
        reload()
    }

    private fun reload() {
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = SettingsState(
                cityName = if (repo.hasLocation()) repo.getCityName() else "Not set",
                invertColors = repo.getInvertColors(),
                showMoon = repo.getShowMoon(),
                showSun = repo.getShowSun(),
                showGolden = repo.getShowGolden(),
                showEclipses = repo.getShowEclipses(),
                showTides = repo.getShowTides(),
                showSeasons = repo.getShowSeasons(),
            )
        }
    }

    fun toggleInvert() {
        viewModelScope.launch(Dispatchers.IO) {
            val newValue = !_state.value.invertColors
            repo.setInvertColors(newValue)
            _state.value = _state.value.copy(invertColors = newValue)
            if (newValue) LightThemeController.setLightTheme() else LightThemeController.setDarkTheme()
        }
    }

    fun toggleMoon() = toggle({ repo.getShowMoon() }, { repo.setShowMoon(it) }) { _state.value = _state.value.copy(showMoon = it) }
    fun toggleSun() = toggle({ repo.getShowSun() }, { repo.setShowSun(it) }) { _state.value = _state.value.copy(showSun = it) }
    fun toggleGolden() = toggle({ repo.getShowGolden() }, { repo.setShowGolden(it) }) { _state.value = _state.value.copy(showGolden = it) }
    fun toggleEclipses() = toggle({ repo.getShowEclipses() }, { repo.setShowEclipses(it) }) { _state.value = _state.value.copy(showEclipses = it) }
    fun toggleTides() = toggle({ repo.getShowTides() }, { repo.setShowTides(it) }) { _state.value = _state.value.copy(showTides = it) }
    fun toggleSeasons() = toggle({ repo.getShowSeasons() }, { repo.setShowSeasons(it) }) { _state.value = _state.value.copy(showSeasons = it) }

    private fun toggle(
        getter: suspend () -> Boolean,
        setter: suspend (Boolean) -> Unit,
        stateUpdater: (Boolean) -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val newValue = !getter()
            setter(newValue)
            stateUpdater(newValue)
        }
    }

    fun reloadCity() {
        viewModelScope.launch(Dispatchers.IO) {
            val name = if (repo.hasLocation()) repo.getCityName() else "Not set"
            _state.value = _state.value.copy(cityName = name)
        }
    }
}

// ---- Screen ----

class SettingsScreen(
    sealedActivity: SealedLightActivity,
    private val repo: AstraltrakRepository,
) : LightScreen<Unit, SettingsViewModel>(sealedActivity) {

    override val viewModelClass: Class<SettingsViewModel>
        get() = SettingsViewModel::class.java

    override fun createViewModel() = SettingsViewModel(repo)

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
                val haptic = rememberHaptic()

                LightTopBar(
                    leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = { haptic(); goBack() }),
                    center = LightTopBarCenter.Text("Settings"),
                    modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
                )

                LightScrollView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 1f.gridUnitsAsDp()),
                ) {
                    // Location
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .lightClickable {
                                haptic()
                                navigateTo(
                                    screenFactory = { LocationScreen(it, repo) },
                                    resultCallback = { result ->
                                        if (result == true) viewModel.reloadCity()
                                    },
                                )
                            }
                            .padding(top = 1.3f.gridUnitsAsDp(), bottom = 1.3f.gridUnitsAsDp()),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            LightText(text = "Location", variant = LightTextVariant.Heading)
                            LightText(text = state.cityName, variant = LightTextVariant.Fine, lighten = true)
                        }
                    }

                    // Invert colors -- separate from feature toggles:
                    // knob LEFT (TOGGLE_ON) = dark mode (LightOS default)
                    // knob RIGHT (TOGGLE_OFF) = light mode (inverted)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .lightClickable { haptic(); viewModel.toggleInvert() }
                            .padding(top = 1.3f.gridUnitsAsDp(), bottom = 1.3f.gridUnitsAsDp()),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LightIcon(
                            icon = if (state.invertColors) LightIcons.TOGGLE_STATE_OFF else LightIcons.TOGGLE_STATE_ON,
                            modifier = Modifier.padding(end = 0.75f.gridUnitsAsDp()),
                        )
                        LightText(text = "Invert colors", variant = LightTextVariant.Heading)
                    }

                    // Feature toggles -- knob LEFT = enabled, knob RIGHT = disabled
                    ToggleRow("Disable Moon phases", state.showMoon) { viewModel.toggleMoon() }
                    ToggleRow("Disable Sun times", state.showSun) { viewModel.toggleSun() }
                    ToggleRow("Disable Golden hour", state.showGolden) { viewModel.toggleGolden() }
                    ToggleRow("Disable Solstice/Equinox", state.showSeasons) { viewModel.toggleSeasons() }
                    ToggleRow("Disable Eclipses", state.showEclipses) { viewModel.toggleEclipses() }
                    ToggleRow("Disable Tides", state.showTides) { viewModel.toggleTides() }

                    // Version
                    LightText(
                        text = "Astraltrak v0.1.0",
                        variant = LightTextVariant.Fine,
                        lighten = true,
                        modifier = Modifier.padding(top = 1f.gridUnitsAsDp()),
                    )
                }

                LightBottomBar(items = listOf())
            }
        }
    }
}

// ---- Toggle row composable ----

@Composable
fun ToggleRow(label: String, isOn: Boolean, onToggle: () -> Unit) {
    val haptic = rememberHaptic()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable { haptic(); onToggle() }
            .padding(top = 1.3f.gridUnitsAsDp(), bottom = 1.3f.gridUnitsAsDp()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LightIcon(
            icon = if (isOn) LightIcons.TOGGLE_STATE_ON else LightIcons.TOGGLE_STATE_OFF,
            modifier = Modifier.padding(end = 0.75f.gridUnitsAsDp()),
        )
        LightText(text = label, variant = LightTextVariant.Heading)
    }
}
