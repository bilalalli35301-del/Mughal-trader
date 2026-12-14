package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.AppLanguage
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.BilalAiTraderTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun readAppNameFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Bilal AI Trader", appName)
    }

    @Test
    fun authScreen_rendersControlsAndSwitchesToRegister() {
        composeRule.setContent {
            BilalAiTraderTheme {
                AuthScreen(
                    language = AppLanguage.ENGLISH,
                    errorMessage = null,
                    isBusy = false,
                    onLanguageChange = {},
                    onLogin = { _, _ -> },
                    onRegister = { _, _, _ -> },
                    onClearError = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_email_input").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_password_input").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_submit_button").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_switch_mode_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_name_input").assertIsDisplayed()
    }
}
