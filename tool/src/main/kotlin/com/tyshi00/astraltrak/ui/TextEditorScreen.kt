package com.tyshi00.astraltrak.ui

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.thelightphone.lp3Keyboard.ui.LayoutOptions
import com.thelightphone.lp3Keyboard.ui.layout.EnShared
import com.thelightphone.lp3Keyboard.ui.viewmodel.EnQwertyLp3KeyboardViewModel
import com.thelightphone.lp3Keyboard.ui.viewmodel.TextFieldKeyboardCallback
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.rememberKeyboardOptions
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightTextInputEditor
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController

/**
 * Full-screen text editor that returns the entered string.
 * Used for city search queries.
 */
class TextEditorScreen(
    sealedActivity: SealedLightActivity,
    private val title: String = "Edit",
    private val initialValue: String = "",
) : SimpleLightScreen<String>(sealedActivity) {

    private val editorKey = System.nanoTime()

    @Composable
    override fun Content() = key(editorKey) {
        val themeColors by LightThemeController.colors.collectAsState()
        val state = rememberTextFieldState(initialValue)
        val keyboardOptionsFlow = rememberKeyboardOptions()

        LightTheme(colors = themeColors) {
            LightTextInputEditor(
                title = title,
                editorKey = editorKey,
                state = state,
                keyboardOptionsFlow = keyboardOptionsFlow,
                onSubmit = { text ->
                    val trimmed = text.toString().trim()
                    goBack(trimmed.ifEmpty { null })
                },
                onBack = { goBack(null) },
                submitIcon = LightIcons.SEARCH,
                singleLine = true,
            )
        }
    }
}

/**
 * Coordinate editor for latitude/longitude entry.
 * Uses embedded keyboard starting on number layout so users don't have
 * to switch away from QWERTY each time.
 */
class CoordinateEditorScreen(
    sealedActivity: SealedLightActivity,
    private val label: String = "Value",
    private val hint: String = "",
) : SimpleLightScreen<String>(sealedActivity) {

    private val editorKey = System.nanoTime()

    @Composable
    override fun Content() = key(editorKey) {
        val themeColors by LightThemeController.colors.collectAsState()
        val state = rememberTextFieldState("")
        val keyboardOptionsFlow = rememberKeyboardOptions()
        val currentOnSubmit by rememberUpdatedState { text: CharSequence ->
            val trimmed = text.toString().trim()
            if (trimmed.toDoubleOrNull() != null) {
                goBack(trimmed)
            }
        }

        val keyboardCallback = remember(state) {
            TextFieldKeyboardCallback(
                state = state,
                singleLine = true,
                onReturn = { currentOnSubmit(state.text) },
                onCapsModeChange = null,
            )
        }

        val keyboardViewModel = viewModel<EnQwertyLp3KeyboardViewModel<Unit>>(
            key = "CoordinateEditor-$editorKey",
            factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val vm = EnQwertyLp3KeyboardViewModel<Unit>(
                        keyboardCallback,
                        keyboardOptionsFlow = keyboardOptionsFlow,
                        optionsForLayout = { LayoutOptions(!it.isRootLayout) },
                    )
                    // Start on number layout instead of QWERTY
                    vm.layoutFlow.value = EnShared.NumberLayout
                    vm.layoutOptionsFlow.value = LayoutOptions(displayCloseButton = true)
                    return vm as T
                }
            }
        )

        LightTheme(colors = themeColors) {
            LightTextInputEditor(
                title = "$label ($hint)",
                state = state,
                onSubmit = { text ->
                    val trimmed = text.toString().trim()
                    if (trimmed.toDoubleOrNull() != null) {
                        goBack(trimmed)
                    }
                },
                onBack = { goBack(null) },
                viewModel = keyboardViewModel,
                submitLabel = "CONFIRM",
                singleLine = true,
            )
        }
    }
}
