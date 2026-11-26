package com.example.pantrypulse

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PantryFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun registerFormAndDemoDinnerLoop() {
        org.junit.Assume.assumeTrue("Keep an existing signed-in account intact.",
            compose.runOnIdle { AuthRepository(compose.activity).userId == null })
        compose.runOnIdle {
            androidx.lifecycle.ViewModelProvider(compose.activity)[AuthViewModel::class.java]
                .awaitSignupConfirmation()
        }
        compose.onNodeWithText("Email code").assertDoesNotExist()
        compose.onNodeWithText("I’ve confirmed, sign in").performScrollTo().performClick()
        compose.onNodeWithText("Sign in  →").assertIsDisplayed()
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Connect your backend").assertDoesNotExist()
        compose.onNodeWithText("Project URL").assertDoesNotExist()
        compose.onNodeWithText("Light").performClick()
        compose.onNodeWithText("Light").assertIsSelected()
        compose.onNodeWithText("Done").performClick()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Light").assertIsSelected()
        compose.onNodeWithText("Dark").performClick()
        compose.onNodeWithText("Dark").assertIsSelected()
        compose.onNodeWithText("System").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.onNodeWithText("New here? Create an account").performScrollTo().performClick()
        compose.onNodeWithText("Your name").assertIsDisplayed()
        compose.onNodeWithText("Email address").performClick()
        compose.onNodeWithText("Email address").assertIsDisplayed()
        compose.onNodeWithText("Back to sign in").performScrollTo().performClick()
        compose.onNodeWithText("Explore the demo").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Find tonight's dinner  →").performScrollTo().performClick()
        compose.onNodeWithText("Make my dinner plan  →").performScrollTo().performClick()
        compose.onNodeWithText("Quick garden skillet").assertIsDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("✓  I cooked this"))
        compose.onNodeWithText("✓  I cooked this").performClick()
        compose.onNodeWithText("I cooked this").performClick()
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Add ingredients first"))
        compose.onNodeWithText("Add ingredients first").assertIsDisplayed()
    }
}
