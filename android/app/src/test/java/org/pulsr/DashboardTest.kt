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

    @Test fun screenshotConsentOnlyLastsUntilPause() {
        fun secure() = ui.runOnIdle {
            ui.activity.window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SECURE != 0
        }
        org.junit.Assert.assertTrue(secure())
        ui.onNodeWithText("Device").performClick()
        ui.onNodeWithText("Allow screenshots").performScrollTo().performClick()
        ui.onNodeWithText("Sleep").performClick()
        org.junit.Assert.assertFalse(secure())
        ui.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        ui.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        org.junit.Assert.assertTrue(secure())
        ui.onNodeWithText("Device").performClick()
        ui.onNodeWithText("Allow screenshots").assertIsOff()
    }

    @Test fun missingWristCountsAreExplicit() {
        ui.onNodeWithText("Health").performClick()
        ui.onNodeWithText("No verified step count",substring=true).performScrollTo().assertIsDisplayed()
    }

    @Test fun navigationAndDemoBoundary() {
        ui.onNodeWithText("EPOCH HEALTH").assertIsDisplayed()
        ui.onNodeWithText("Explore synthetic demo").performScrollTo().performClick()
        ui.onNodeWithText("DEMO  •  SYNTHETIC DATA").assertExists()
        ui.onNodeWithText("Sleep").performClick()
        ui.onNodeWithText("SLEEP DEBT   /   MON–SUN").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Show nightly changes").performScrollTo().performClick()
        ui.onNodeWithText("Hide nightly changes").assertExists()
        ui.onNodeWithText("Save entry").assertDoesNotExist()
        ui.onNodeWithText("Device").performClick()
        ui.onNodeWithText("Scan nearby").assertExists()
        ui.onNodeWithText("Health").performClick()
        ui.onNodeWithText("DEMO  •  SYNTHETIC DATA").assertDoesNotExist()
        ui.onNodeWithText("Sleeping pulse").assertExists()
    }

    @Test fun automaticSleepWithoutEntryFields() {
        ui.onNodeWithText("Sleep").performClick()
        ui.onNodeWithText("ESTIMATED SLEEP   /   LAST NIGHT").assertExists()
        ui.onNodeWithText("Journal").assertDoesNotExist()
        ui.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        ui.onNodeWithText("Health").performClick()
        ui.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    @Test fun sleepZoomAndPlaceholders() {
        for (width in listOf(5,60,1440)) for (minute in 0..1439) {
            val left = sleepViewport(minute,width)
            org.junit.Assert.assertTrue(left >= 0 && left + width <= 1440 && minute in left until left+width)
        }
        ui.onNodeWithText("Sleep").performClick()
        ui.onNodeWithText("5m").performScrollTo().performClick()
        ui.onNodeWithContentDescription("Inspect sleep timeline").performScrollTo().performTouchInput { swipeRight() }
        for (stage in listOf("Awake","REM","Light","Deep")) ui.onNodeWithText(stage).assertExists()
        ui.onNodeWithText("Sleep stages unavailable",substring=true).assertExists()
        ui.onNodeWithText("OVERNIGHT BREATHING   /   EXPERIMENTAL").performScrollTo().assertIsDisplayed()
    }

    @Test fun localTimeAcrossMidnight() {
        val zone = java.time.ZoneOffset.ofHours(1)
        for (step in listOf(1,12,288)) {
            val w = PulseWindow(23L*3600-step,step,listOf(null,null))
            org.junit.Assert.assertEquals("00:00:00",w.selectionTime(1,zone))
            org.junit.Assert.assertEquals("23:59:59",w.copy(start=23L*3600-1).selectionTime(0,zone))
        }
    }

    @Test fun chartRangeAndRecoveryDetail() {
        ui.onNodeWithText("Explore synthetic demo").performScrollTo().performClick()
        ui.onNodeWithText("1h").performScrollTo().performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("12s bins",substring=true).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithContentDescription("Heart rate from",substring=true).performScrollTo().performTouchInput { click(center) }
        ui.onNodeWithText("12s average from shown time").assertExists()
        ui.onNodeWithText("Resume").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.onNodeWithText("12s bins",substring=true).assertExists()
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
        ui.onNodeWithText("Save adult profile").assertDoesNotExist()
    }
}
