package com.example.pantrypulse

import android.content.res.Configuration
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.os.LocaleListCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class LanguageSettingsTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun tamilPersistsAndArabicUsesRtlWithoutChangingThemeOrAccount() {
        var original = ""
        var originalPreference: String? = null
        var user: String? = null
        var theme = ""
        compose.runOnIdle {
            original = AppCompatDelegate.getApplicationLocales().toLanguageTags()
            val prefs = compose.activity.getSharedPreferences("appearance", 0)
            originalPreference = prefs.getString("language", null)
            theme = prefs.getString("visual_theme", "PULSE")!!
            user = AuthRepository(compose.activity).userId
        }
        fun openSettingsIfNeeded() {
            val appearance = compose.activity.localizedText("Appearance")
            if (compose.onAllNodesWithText(appearance).fetchSemanticsNodes().isEmpty()) {
                val label = compose.activity.localizedText("Settings")
                if (user != null) compose.onAllNodesWithText(label).onLast().performClick()
                else compose.onNodeWithContentDescription(label).performClick()
            }
        }
        fun choose(tag: String) {
            openSettingsIfNeeded()
            val current = compose.activity.resources.configuration.locales[0].language
            compose.onNodeWithText(appLanguages.firstOrNull { it.tag == current }?.nativeName ?: "English")
                .performScrollTo().performClick()
            compose.onAllNodesWithText(appLanguages.first { it.tag == tag }.nativeName).onLast().performClick()
            compose.waitUntil(15_000) { AppCompatDelegate.getApplicationLocales()[0]?.language == tag }
            compose.waitForIdle()
        }
        try {
            assertEquals(10, appLanguages.size)
            assertEquals(10, appLanguages.map { it.tag }.distinct().size)
            // Every supported locale has translated core screens, not only a picker label.
            appLanguages.forEach { language ->
                val context = compose.activity.createConfigurationContext(
                    Configuration(compose.activity.resources.configuration).apply {
                        setLocale(Locale.forLanguageTag(language.tag))
                    })
                assertTrue(context.getString(R.string.copy_settings_48).isNotBlank())
                assertTrue(context.getString(R.string.copy_choose_your_app_language_71).isNotBlank())
                if (language.tag != "en") assertNotEquals("Settings", context.getString(R.string.copy_settings_48))
            }
            choose("ta")
            openSettingsIfNeeded()
            compose.onNodeWithText("தோற்றம்").performScrollTo().assertIsDisplayed()
            compose.activityRule.scenario.recreate()
            openSettingsIfNeeded()
            compose.onNodeWithText("தமிழ்").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("தோற்றம்").assertExists()
            choose("ar")
            openSettingsIfNeeded()
            compose.onNodeWithText("المظهر").performScrollTo().assertIsDisplayed()
            compose.runOnIdle {
                assertEquals(View.LAYOUT_DIRECTION_RTL, compose.activity.resources.configuration.layoutDirection)
                assertEquals(user, AuthRepository(compose.activity).userId)
                assertEquals(theme, compose.activity.getSharedPreferences("appearance", 0).getString("visual_theme", "PULSE"))
            }
        } finally {
            compose.runOnIdle {
                val editor = compose.activity.getSharedPreferences("appearance", 0).edit()
                if (originalPreference == null) editor.remove("language") else editor.putString("language", originalPreference)
                editor.apply()
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(original))
            }
            compose.waitForIdle()
        }
    }
}
