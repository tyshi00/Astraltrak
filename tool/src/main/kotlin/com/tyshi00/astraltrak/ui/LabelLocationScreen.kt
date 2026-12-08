package com.tyshi00.astraltrak.ui

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.rememberKeyboardOptions
import com.thelightphone.sdk.ui.LightTextInputEditor
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController

/**
 * Full-screen editor for labeling a location.
 * Pre-filled with a suggested name (city name or coordinate string).
 * Returns the trimmed label, or null if the user backed out.
 */
class LabelLocationScreen(
    sealedActivity: SealedLightActivity,
    private val suggestedLabel: String,
) : SimpleLightScreen<String>(sealedActivity) {

    private val editorKey = System.nanoTime()

    @Composable
    override fun Content() = key(editorKey) {
        val themeColors by LightThemeController.colors.collectAsState()
        val state = rememberTextFieldState("")
        val keyboardOptionsFlow = rememberKeyboardOptions()

        LightTheme(colors = themeColors) {
            LightTextInputEditor(
                title = "Label this location",
                editorKey = editorKey,
                state = state,
                keyboardOptionsFlow = keyboardOptionsFlow,
                onSubmit = { text ->
                    val trimmed = text.toString().trim()
                    if (trimmed.isNotEmpty()) goBack(trimmed)
                },
                onBack = { goBack(null) },
                submitLabel = "CONFIRM",
                singleLine = true,
            )
        }
    }
}
