package com.tyshi00.astraltrak.ui

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import com.thelightphone.lp3Keyboard.ui.NumberLayout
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
 * Starts with an empty field each time (key(editorKey) forces fresh state).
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

        LightTheme(colors = themeColors) {
            LightTextInputEditor(
                title = "$label ($hint)",
                editorKey = editorKey,
                state = state,
                keyboardOptionsFlow = keyboardOptionsFlow,
                onSubmit = { text ->
                    val trimmed = text.toString().trim()
                    if (trimmed.toDoubleOrNull() != null) {
                        goBack(trimmed)
                    }
                },
                onBack = { goBack(null) },
                submitLabel = "CONFIRM",
                singleLine = true,
                initialLayout = NumberLayout,
            )
        }
    }
}
