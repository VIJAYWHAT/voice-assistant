package com.friday.assistant

import android.os.Build
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.friday.assistant.platform.granted
import com.friday.assistant.platform.notificationsReady
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DashboardTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun awaitDashboard() {
        compose.onNodeWithTag("Diagnostics").performClick()
        compose.waitUntil(10000) {
            compose.onAllNodesWithText("Signal test").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test fun launchesIdleWithoutStartingMicrophone() {
        awaitDashboard()
        compose.onNodeWithText("FRIDAY").assertIsDisplayed()
        compose.onNodeWithText("Stopped").assertExists()
        compose.onNodeWithText("Start phone mic test").assertExists()
        compose.onNodeWithText("Stop test").assertDoesNotExist()
    }

    @Test fun testButtonsRespectCurrentAccess() {
        awaitDashboard()
        val app = compose.activity
        val ready = app.granted(android.Manifest.permission.RECORD_AUDIO) && app.notificationsReady() &&
            app.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_MICROPHONE)
        fun checkControl(text: String, enabled: Boolean) {
            val button = compose.onNodeWithText(text)
            if (enabled) button.assertIsEnabled() else button.assertIsNotEnabled()
        }
        checkControl("Start phone mic test", ready)
        checkControl("Test Bluetooth mic", ready && app.granted(android.Manifest.permission.BLUETOOTH_CONNECT))
    }

    @Test fun systemSnapshotMatchesPlatformAndMediaOpens() {
        awaitDashboard()
        compose.onNodeWithText("Device").performClick()
        compose.onNodeWithText("${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}").assertIsDisplayed()
        compose.onNodeWithText("Default dialer").assertExists()
        compose.onNodeWithText("Native call control").assertExists()
        // Native call control remains blocked until Module 04.
        compose.onAllNodesWithText("Unsupported").onFirst().assertExists()
        compose.onAllNodesWithText("Passed").assertCountEquals(0)
        compose.onNodeWithText("Media").performClick()
        compose.onNodeWithText("Notification listener").assertIsDisplayed()
        compose.onNodeWithText("Sessions").assertExists()
    }

    @Test fun visitsEveryDestinationAndChecksTheModelWithoutRecording() {
        compose.onNodeWithTag("Home").assertIsSelected()
        compose.onNodeWithText("Open Voice Lab").assertExists()
        compose.onNodeWithTag("Permissions").performClick()
        compose.onNodeWithText("Nearby devices").assertExists()
        compose.onNodeWithText("Background microphone").assertExists()
        compose.onNodeWithTag("Settings").performClick()
        compose.onNodeWithText("Voice Lab defaults").assertExists()
        compose.onNodeWithTag("Diagnostics").performClick()
        compose.onNodeWithText("Signal test").assertExists()
        compose.onNodeWithTag("Voice Lab").performClick()
        compose.onNodeWithText("Start Listening").assertExists()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("SHA-256 verified").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Test model loading").assertIsEnabled()
        compose.onNodeWithTag("Home").performClick()
        compose.onNodeWithText("Preferred mode").assertExists()
    }

    @Test fun typedPreviewDoesNotDispatchAndCanBeCleared() {
        compose.onNodeWithTag("Voice Lab").performClick()
        val input = compose.onNodeWithTag("sentence")
        input.performScrollTo().performTextInput("Hey Friday, play music.")
        compose.onNodeWithText("Analyze Text").performScrollTo().performClick()
        compose.onNodeWithText("PLAY_MUSIC").assertExists()
        compose.onNodeWithText("Diagnostic mode — no action executed.").assertExists()
        input.performTextReplacement("Do not answer the call")
        compose.onNodeWithText("Analyze Text").performClick()
        compose.onNodeWithText("UNKNOWN").assertExists()
        compose.onNodeWithText("Clear Text").performScrollTo().performClick()
        compose.onNodeWithText("UNKNOWN").assertDoesNotExist()
    }

    @Test fun savedPreferenceSurvivesActivityRecreation() {
        val settings = com.friday.assistant.platform.SettingsStore(compose.activity)
        val original = settings.state.value
        val next = if (original.timeout == 5) 10 else 5
        try {
            compose.onNodeWithTag("Settings").performClick()
            compose.onNodeWithText(next.toString()).performScrollTo().performClick()
            compose.activityRule.scenario.recreate()
            compose.waitUntil(10000) {
                compose.onAllNodesWithText(next.toString()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(next.toString()).assertIsSelected()
            org.junit.Assert.assertEquals(next,
                com.friday.assistant.platform.SettingsStore(compose.activity).state.value.timeout)
        } finally {
            settings.save(compose.activity, original)
        }
    }
}
