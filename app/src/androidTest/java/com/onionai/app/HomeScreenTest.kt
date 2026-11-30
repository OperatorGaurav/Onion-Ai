package com.onionai.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.onionai.app.core.database.InspectionSummary
import com.onionai.app.feature.home.HomeScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule val composeTestRule = createComposeRule()

    @Test fun homeShowsDashboardAndInspectionAction() {
        composeTestRule.setContent {
            HomeScreen(onNewInspectionClick = {}, onHistoryClick = {}, recentInspections = listOf(
                InspectionSummary("test", System.currentTimeMillis(), "IN_PROGRESS", 2)
            ))
        }
        composeTestRule.onNodeWithText("OnionAI").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hello, Harsh! 👋").assertIsDisplayed()
        composeTestRule.onNodeWithText("Today’s Dashboard").assertIsDisplayed()
        composeTestRule.onNodeWithText("— kg").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Notifications").assertIsDisplayed()
        composeTestRule.onNodeWithText("Inspection").assertIsDisplayed()
        composeTestRule.onNodeWithText("Reports").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_nav_guide").assertIsDisplayed()
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
        composeTestRule.onNodeWithText("Replay Introduction").assertIsDisplayed()
        assert(composeTestRule.onAllNodesWithTag("home_nav_profile").fetchSemanticsNodes().isEmpty())
    }

    @Test fun topRightProfileActionRemainsAvailable() {
        var openedProfile = false
        composeTestRule.setContent { HomeScreen({}, {}, onProfileClick = { openedProfile = true }) }
        composeTestRule.onNodeWithContentDescription("Profile").assertIsDisplayed().performClick()
        assert(openedProfile)
        assert(composeTestRule.onAllNodesWithTag("home_nav_profile").fetchSemanticsNodes().isEmpty())
    }

    @Test fun inspectionOffersResumeAndStartNew() {
        var resumed: String? = null
        composeTestRule.setContent {
            HomeScreen(onNewInspectionClick = {}, onHistoryClick = {},
                recentInspections = listOf(InspectionSummary("saved-active", System.currentTimeMillis(), "IN_PROGRESS", 2)),
                onResumeInspectionClick = { resumed = it })
        }
        composeTestRule.onNodeWithText("Inspection").performClick()
        composeTestRule.onNodeWithText("Resume Inspection", ignoreCase = true).assertIsDisplayed().performClick()
        assert(resumed == "saved-active")
    }

    @Test fun inspectionWithoutActiveSessionOffersStartNew() {
        var started = false
        composeTestRule.setContent { HomeScreen(onNewInspectionClick = { started = true }, onHistoryClick = {}) }
        composeTestRule.onNodeWithText("Inspection").performClick()
        composeTestRule.onNodeWithText("Start New Inspection", ignoreCase = true).performClick()
        assert(started)
    }

    @Test fun replayIntroductionButtonInvokesTheExistingReplayCallback() {
        var replayed = false
        composeTestRule.setContent {
            HomeScreen(onNewInspectionClick = {}, onHistoryClick = {}, onReplayIntroduction = { replayed = true })
        }
        composeTestRule.onNodeWithText("Replay Introduction").assertIsDisplayed().performClick()
        assert(replayed)
    }
}
