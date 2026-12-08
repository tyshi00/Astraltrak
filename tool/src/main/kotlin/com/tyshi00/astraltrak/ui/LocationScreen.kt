package com.tyshi00.astraltrak.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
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
import com.thelightphone.sdk.ui.lightClickable
import com.tyshi00.astraltrak.data.AstraltrakRepository
import com.tyshi00.astraltrak.data.CityDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ---- State ----

data class LocationState(
    val currentCity: String = "Not set",
    val currentLat: String = "",
    val currentLng: String = "",
    val hasLocation: Boolean = false,
    val saved: Boolean = false,
)

// ---- ViewModel ----

class LocationViewModel(private val repo: AstraltrakRepository) : LightViewModel<Boolean>() {

    private val _state = MutableStateFlow(LocationState())
    val state: StateFlow<LocationState> = _state.asStateFlow()

    override fun onScreenShow(screen: SimpleLightScreen<Boolean>) {
        super.onScreenShow(screen)
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.hasLocation()) {
                val lat = repo.getLatitude() ?: 0.0
                val lng = repo.getLongitude() ?: 0.0
                _state.value = LocationState(
                    currentCity = repo.getCityName(),
                    currentLat = String.format("%.4f", lat),
                    currentLng = String.format("%.4f", lng),
                    hasLocation = true,
                )
            }
        }
    }

    fun saveLabeledCity(city: CityDatabase.City, label: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setLocation(city.lat, city.lng, label)
            _state.value = _state.value.copy(
                currentCity = label,
                currentLat = String.format("%.4f", city.lat),
                currentLng = String.format("%.4f", city.lng),
                hasLocation = true,
                saved = true,
            )
        }
    }

    fun saveLabeledManual(lat: Double, lng: Double, label: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.setLocation(lat, lng, label)
            _state.value = _state.value.copy(
                currentCity = label,
                currentLat = String.format("%.4f", lat),
                currentLng = String.format("%.4f", lng),
                hasLocation = true,
                saved = true,
            )
        }
    }

    fun updateLabel(newLabel: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val lat = repo.getLatitude() ?: return@launch
            val lng = repo.getLongitude() ?: return@launch
            repo.setLocation(lat, lng, newLabel)
            _state.value = _state.value.copy(currentCity = newLabel, saved = true)
        }
    }
}

// ---- Screen ----

class LocationScreen(
    sealedActivity: SealedLightActivity,
    private val repo: AstraltrakRepository,
) : LightScreen<Boolean, LocationViewModel>(sealedActivity) {

    override val viewModelClass: Class<LocationViewModel>
        get() = LocationViewModel::class.java

    override fun createViewModel() = LocationViewModel(repo)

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
                    leftButton = LightBarButton.LightIcon(
                        icon = LightIcons.BACK,
                        onClick = { haptic(); goBack(state.saved) },
                    ),
                    center = LightTopBarCenter.Text("Location"),
                    modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
                )

                LightScrollView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 1f.gridUnitsAsDp()),
                ) {
                    // Current location display
                    LightText(text = "Current", variant = LightTextVariant.Detail, lighten = true)
                    LightText(
                        text = if (state.hasLocation) state.currentCity else "Not set",
                        variant = LightTextVariant.Copy,
                        modifier = Modifier.padding(top = 0.25f.gridUnitsAsDp()),
                    )
                    if (state.currentLat.isNotEmpty()) {
                        LightText(
                            text = "${state.currentLat}, ${state.currentLng}",
                            variant = LightTextVariant.Fine,
                            lighten = true,
                        )
                    }

                    // Edit label (only when location exists)
                    if (state.hasLocation) {
                        LightText(
                            text = "Edit label",
                            variant = LightTextVariant.Fine,
                            modifier = Modifier
                                .lightClickable { haptic()
                                    navigateTo(
                                        screenFactory = {
                                            LabelLocationScreen(it, state.currentCity)
                                        },
                                        resultCallback = { label ->
                                            if (label != null) viewModel.updateLabel(label)
                                        },
                                    )
                                }
                                .padding(vertical = 0.5f.gridUnitsAsDp()),
                        )
                    }

                    Spacer(modifier = Modifier.height(0.75f.gridUnitsAsDp()))

                    // City search
                    LightText(
                        text = "Search cities",
                        variant = LightTextVariant.Copy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .lightClickable { haptic()
                                navigateTo(
                                    screenFactory = { CitySearchScreen(it) },
                                    resultCallback = { city ->
                                        if (city != null) {
                                            navigateTo(
                                                screenFactory = {
                                                    LabelLocationScreen(it, city.displayName)
                                                },
                                                resultCallback = { label ->
                                                    val finalLabel = label ?: city.displayName
                                                    viewModel.saveLabeledCity(city, finalLabel)
                                                },
                                            )
                                        }
                                    },
                                )
                            }
                            .padding(vertical = 0.75f.gridUnitsAsDp()),
                    )

                    Spacer(modifier = Modifier.height(0.5f.gridUnitsAsDp()))

                    // Manual entry
                    LightText(
                        text = "Manual entry",
                        variant = LightTextVariant.Copy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .lightClickable { haptic()
                                navigateTo(
                                    screenFactory = {
                                        CoordinateEditorScreen(
                                            it,
                                            label = "Latitude",
                                            hint = "-90 to 90",
                                        )
                                    },
                                    resultCallback = { latStr ->
                                        if (latStr != null) {
                                            val lat = latStr.toDoubleOrNull() ?: return@navigateTo
                                            navigateTo(
                                                screenFactory = {
                                                    CoordinateEditorScreen(
                                                        it,
                                                        label = "Longitude",
                                                        hint = "-180 to 180",
                                                    )
                                                },
                                                resultCallback = { lngStr ->
                                                    if (lngStr != null) {
                                                        val lng = lngStr.toDoubleOrNull() ?: return@navigateTo
                                                        val suggestion = "${String.format("%.2f", lat)}, ${String.format("%.2f", lng)}"
                                                        navigateTo(
                                                            screenFactory = {
                                                                LabelLocationScreen(it, suggestion)
                                                            },
                                                            resultCallback = { label ->
                                                                val finalLabel = label ?: suggestion
                                                                viewModel.saveLabeledManual(lat, lng, finalLabel)
                                                            },
                                                        )
                                                    }
                                                },
                                            )
                                        }
                                    },
                                )
                            }
                            .padding(vertical = 0.75f.gridUnitsAsDp()),
                    )
                    LightText(
                        text = "Enter latitude, longitude, then label",
                        variant = LightTextVariant.Fine,
                        lighten = true,
                        modifier = Modifier.padding(bottom = 0.5f.gridUnitsAsDp()),
                    )
                }

                LightBottomBar(items = listOf())
            }
        }
    }
}
