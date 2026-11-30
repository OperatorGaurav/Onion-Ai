package com.onionai.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.onionai.app.feature.home.HomeScreen
import com.onionai.app.core.database.InspectionSummary
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testHomeScreenDisplaysCorrectly() {
        var scanClicked = false
        var historyClicked = false

        composeTestRule.setContent {
            HomeScreen(
                onNewInspectionClick = { scanClicked = true },
                onHistoryClick = { historyClicked = true },
                recentInspections = listOf(InspectionSummary("INSP-TEST-001", 1_791_700_000_000, "IN_PROGRESS", 2))
            )
        }

        // Verify all elements are displayed
        composeTestRule.onNodeWithText("OnionAI").assertIsDisplayed()
        composeTestRule.onNodeWithText("Onion Quality Assessment").assertIsDisplayed()
        composeTestRule.onNodeWithText("SIH 26031 - Offline-first onion grading").assertIsDisplayed()
        composeTestRule.onNodeWithText("New Inspection").assertIsDisplayed()
        composeTestRule.onNodeWithText("History").assertIsDisplayed()
        composeTestRule.onNodeWithText("Status: Ready (Offline Mode)")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Policy: AGMARK_Onion_Grade_A v1.0.0")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Most recent inspections on this device.")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("INSP-TEST-001")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("2 capture(s) · Not graded", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("In progress")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun testNewInspectionClickTriggersCallback() {
        var scanClicked = false

        composeTestRule.setContent {
            HomeScreen(
                onNewInspectionClick = { scanClicked = true },
                onHistoryClick = {}
            )
        }

        composeTestRule.onNodeWithText("New Inspection").performClick()
        assert(scanClicked) { "New Inspection click should trigger callback" }
    }

    @Test
    fun testHistoryClickTriggersCallback() {
        var historyClicked = false

        composeTestRule.setContent {
            HomeScreen(
                onNewInspectionClick = {},
                onHistoryClick = { historyClicked = true }
            )
        }

        composeTestRule.onNodeWithText("History").performClick()
        assert(historyClicked) { "History click should trigger callback" }
    }
}
