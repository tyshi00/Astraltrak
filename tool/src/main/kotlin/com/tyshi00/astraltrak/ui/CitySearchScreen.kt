package com.tyshi00.astraltrak.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import com.tyshi00.astraltrak.data.CityDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CitySearchState(
    val query: String = "",
    val results: List<CityDatabase.City> = emptyList(),
)

class CitySearchViewModel : LightViewModel<CityDatabase.City>() {

    private val _state = MutableStateFlow(CitySearchState())
    val state: StateFlow<CitySearchState> = _state.asStateFlow()

    fun onQueryChanged(query: String) {
        _state.value = CitySearchState(
            query = query,
            results = CityDatabase.search(query),
        )
    }

    override fun onScreenShow(screen: SimpleLightScreen<CityDatabase.City>) {
        super.onScreenShow(screen)
        // Show some defaults
        _state.value = CitySearchState(
            query = "",
            results = CityDatabase.cities.take(15),
        )
    }
}

class CitySearchScreen(
    sealedActivity: SealedLightActivity,
) : LightScreen<CityDatabase.City, CitySearchViewModel>(sealedActivity) {

    override val viewModelClass: Class<CitySearchViewModel>
        get() = CitySearchViewModel::class.java

    override fun createViewModel() = CitySearchViewModel()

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
                    leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = { haptic(); goBack(null) }),
                    center = LightTopBarCenter.Text("Search Cities"),
                    rightButton = LightBarButton.LightIcon(
                        icon = LightIcons.SEARCH,
                        onClick = {
                            haptic()
                            navigateTo(
                                screenFactory = {
                                    TextEditorScreen(
                                        it,
                                        title = "Search",
                                        initialValue = state.query,
                                    )
                                },
                                resultCallback = { result ->
                                    if (result != null) viewModel.onQueryChanged(result)
                                },
                            )
                        },
                    ),
                    modifier = Modifier.padding(bottom = 0.5f.gridUnitsAsDp()),
                )

                if (state.query.isNotEmpty()) {
                    LightText(
                        text = "Results for \"${state.query}\"",
                        variant = LightTextVariant.Detail,
                        lighten = true,
                        modifier = Modifier.padding(
                            horizontal = 1f.gridUnitsAsDp(),
                            vertical = 0.25f.gridUnitsAsDp(),
                        ),
                    )
                }

                LightScrollView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 1f.gridUnitsAsDp()),
                ) {
                    if (state.results.isEmpty() && state.query.isNotEmpty()) {
                        LightText(
                            text = "No cities found. Try a different search or use manual entry.",
                            variant = LightTextVariant.Fine,
                            lighten = true,
                            modifier = Modifier.padding(vertical = 1f.gridUnitsAsDp()),
                        )
                    } else {
                        state.results.forEach { city ->
                            LightText(
                                text = city.displayName,
                                variant = LightTextVariant.Copy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .lightClickable { haptic(); goBack(city) }
                                    .padding(vertical = 0.6f.gridUnitsAsDp()),
                            )
                            LightText(
                                text = "${String.format("%.2f", city.lat)}, ${String.format("%.2f", city.lng)}",
                                variant = LightTextVariant.Fine,
                                lighten = true,
                                modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
                            )
                        }
                    }
                }

                LightBottomBar(items = listOf())
            }
        }
    }
}
