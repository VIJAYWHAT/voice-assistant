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
        val ready = app.granted(android.Manifest.permission.RECORD_AUDIO) && app.notificationsReady()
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
        // Native call control must report Unsupported, never Passed or Available, in Module 01.
        compose.onAllNodesWithText("Unsupported").onFirst().assertExists()
        compose.onAllNodesWithText("Passed").assertCountEquals(0)
        compose.onNodeWithText("Media").performClick()
        compose.onNodeWithText("Notification listener").assertIsDisplayed()
        compose.onNodeWithText("Sessions").assertExists()
    }
}
