package com.example.pantrypulse

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pantrypulse.ui.theme.VisualTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeSettingsTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun fiveVisualThemesPersistIndependentlyOfDisplayMode() {
        lateinit var originalTheme: VisualTheme
        lateinit var originalMode: ThemeMode
        var signedIn = false
        compose.runOnIdle {
            val appearance = ViewModelProvider(compose.activity)[AppearanceViewModel::class.java]
            originalTheme = appearance.visualTheme
            originalMode = appearance.mode
            signedIn = AuthRepository(compose.activity).userId != null
        }
        fun openSettings() {
            if (signedIn) compose.onAllNodesWithText("Settings").onLast().performClick()
            else compose.onNodeWithContentDescription("Settings").performClick()
        }
        try {
            openSettings()
            listOf("Pulse", "Garden", "Citrus", "Aurora", "Cosmic").forEach { title ->
                compose.onNodeWithText(title).performScrollTo().performClick()
                compose.onNodeWithText(title).assertIsSelected()
            }
            compose.onNodeWithText("Dark").performScrollTo().performClick()
            compose.activityRule.scenario.recreate()
            if (!signedIn) openSettings()
            compose.onNodeWithText("Cosmic").performScrollTo().assertIsSelected()
            compose.onNodeWithText("Dark").performScrollTo().assertIsSelected()
            compose.onNodeWithText("Light").performClick()
            compose.onNodeWithText("Light").assertIsSelected()
            compose.onNodeWithText("Garden").performScrollTo().performClick()
            compose.onNodeWithText("Garden").assertIsSelected()
        } finally {
            compose.runOnIdle {
                ViewModelProvider(compose.activity)[AppearanceViewModel::class.java].apply {
                    select(originalMode)
                    selectVisualTheme(originalTheme)
                }
            }
        }
    }
}
