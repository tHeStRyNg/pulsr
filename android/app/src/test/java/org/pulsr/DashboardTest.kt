package org.pulsr

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DashboardTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun navigationAndDemoBoundary() {
        ui.onNodeWithText("EPOCH Health").assertIsDisplayed()
        ui.onNodeWithText("Explore synthetic demo").performScrollTo().performClick()
        ui.onNodeWithText("DEMO  •  SYNTHETIC DATA").assertExists()
        ui.onNodeWithText("Journal").performClick()
        ui.onNodeWithText("Save entry").assertDoesNotExist()
        ui.onNodeWithText("Device").performClick()
        ui.onNodeWithText("Scan nearby").assertExists()
        ui.onNodeWithText("Health").performClick()
        ui.onNodeWithText("DEMO  •  SYNTHETIC DATA").assertDoesNotExist()
        ui.onNodeWithText("Resting HR · journal").assertExists()
    }

    @Test fun manualEntryPersistsAndDeletes() {
        ui.onNodeWithText("Journal").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("Save entry").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Overnight SDNN · ms").performScrollTo().performTextInput("45")
        ui.onNodeWithText("Save entry").performScrollTo().performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("Saved on this phone").fetchSemanticsNodes().isNotEmpty() }
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Journal").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("Delete entry").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("45").assertExists()
        ui.onNodeWithText("Delete entry").performScrollTo().performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("Deleted").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun chartRangeAndRecoveryDetail() {
        ui.onNodeWithText("Explore synthetic demo").performScrollTo().performClick()
        ui.onNodeWithText("1h").performScrollTo().performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("12s bins",substring=true).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("RECOVERY").performScrollTo().performClick()
        ui.onNodeWithText("7-day trend").assertExists()
        ui.onNodeWithText("Overnight SDNN").assertExists()
    }

    @Test fun simulatedHealthspanAndTrend() {
        ui.onNodeWithText("Explore synthetic demo").performScrollTo().performClick()
        ui.onNodeWithText("Health").performClick()
        ui.onNodeWithText("Healthspan",substring=true).performScrollTo().performClick()
        ui.onNodeWithText("EPOCH AGE").assertExists()
        ui.onNodeWithText("Lean body mass",substring=true).performScrollTo().performClick()
        ui.onNodeWithText("6 months").performClick()
        ui.onNodeWithText("WEEKLY HISTORY",substring=true).assertExists()
        ui.onNodeWithText("Device").performClick()
        ui.onNodeWithText("Health").performClick()
        ui.onNodeWithText("Healthspan",substring=true).performScrollTo().performClick()
        ui.onNodeWithText("Save adult profile").assertIsNotEnabled()
    }
}
