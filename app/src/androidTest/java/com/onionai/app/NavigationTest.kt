package com.onionai.app

import android.Manifest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.onionai.app.OnionAIApplication
import com.onionai.app.core.database.INSPECTION_STATUS_COMPLETED
import com.onionai.app.navigation.AppNavHost
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class NavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun grantCameraPermission() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.grantRuntimePermission(
            instrumentation.targetContext.packageName,
            Manifest.permission.CAMERA
        )
    }

    @Test
    fun testHomeToScanNavigation() {
        composeTestRule.setContent { AppNavHost() }

        // Verify Home screen is displayed
        composeTestRule.onNodeWithText("OnionAI").assertIsDisplayed()
        composeTestRule.onNodeWithText("Inspection").assertIsDisplayed()

        // Open the inspection chooser, then start a new session.
        composeTestRule.onNodeWithText("Inspection").performClick()
        composeTestRule.onNodeWithText("Start New Inspection", ignoreCase = true).performClick()

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule.onAllNodesWithText("Scan").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Scan").assertIsDisplayed()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule.onAllNodesWithText("Live camera preview active")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Live camera preview active").assertIsDisplayed()
    }

    @Test
    fun topRightProfileIconStillOpensProfilePage() {
        composeTestRule.setContent { AppNavHost() }
        composeTestRule.onNodeWithContentDescription("Profile").performClick()
        composeTestRule.onNodeWithText("Profile").assertIsDisplayed()
        composeTestRule.onNodeWithText("Edit profile").assertIsDisplayed()
    }

    @Test
    fun testHomeToHistoryNavigation() {
        val reportNumber = createReportableInspection()
        composeTestRule.setContent { AppNavHost() }

        composeTestRule.onNodeWithText("Reports").performClick()
        openHistoryFromReport(reportNumber)

        composeTestRule.onNodeWithText("History").assertIsDisplayed()
    }

    @Test
    fun testScanCapturesMultiplePrivateImagesWithoutAnalyzing() {
        val reportNumber = createReportableInspection()
        composeTestRule.setContent { AppNavHost() }

        composeTestRule.onNodeWithText("Inspection").performClick()
        composeTestRule.onNodeWithText("Start New Inspection", ignoreCase = true).performClick()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule.onAllNodesWithText("Scan").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule.onAllNodesWithText("Live camera preview active")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Capture photo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("capture_count").assertIsDisplayed()

        val capturesRoot = File(
            InstrumentationRegistry.getInstrumentation().targetContext.filesDir,
            "inspection-captures"
        )
        composeTestRule.onNodeWithText("Capture photo").performClick()
        composeTestRule.waitUntil(timeoutMillis = 30_000) {
            composeTestRule.onAllNodesWithText("1 capture(s)", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Capture photo").performClick()
        composeTestRule.waitUntil(timeoutMillis = 30_000) {
            composeTestRule.onAllNodesWithText("2 capture(s)", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Review 1", substring = true).performClick()
        composeTestRule.onNodeWithText("Captured image").assertIsDisplayed()
        composeTestRule.onNodeWithText("°", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule.onAllNodesWithText("Mean relative luminance", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Preliminary image-quality metrics")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Mean relative luminance", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("No validated pass/fail thresholds", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Not assessed: onion visibility", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Close", ignoreCase = true).performClick()

        val sessionDirectories = capturesRoot.listFiles().orEmpty()
            .filter { it.isDirectory }
            .sortedByDescending(File::lastModified)
        val twoImageSession = sessionDirectories.firstOrNull { directory ->
            directory.listFiles().orEmpty().count { it.extension == "jpg" && it.length() > 0 } >= 2
        }
        assert(twoImageSession != null) { "Two captured JPEG files should exist in app-private session storage" }
        assert(twoImageSession!!.listFiles().orEmpty().filter { it.extension == "jpg" }.map { it.name }.distinct().size >= 2) {
            "Each capture should use a unique filename"
        }

        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as OnionAIApplication
        val savedInspection = runBlocking {
            app.appModule.inspectionRepository.getInspection(twoImageSession.name)
        }
        assert(savedInspection?.captures?.size == 2) { "Both captures should be persisted for the inspection" }
        Espresso.pressBack()
        composeTestRule.onNodeWithText("Reports").performClick()
        openHistoryFromReport(reportNumber)
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule.onAllNodesWithContentDescription("Open inspection ${twoImageSession.name}")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithContentDescription("Open inspection ${twoImageSession.name}").performClick()
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule.onAllNodesWithText("2 capture(s)", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Review 1", substring = true).performClick()
        composeTestRule.onNodeWithText("Captured image").assertIsDisplayed()
        composeTestRule.onNodeWithText("Close", ignoreCase = true).performClick()
        Espresso.pressBack()
        composeTestRule.onNodeWithText("History").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Navigate to Home").performClick()
        composeTestRule.onNodeWithText("OnionAI").assertIsDisplayed()
    }

    @Test
    fun testHistoryBackToHome() {
        val reportNumber = createReportableInspection()
        composeTestRule.setContent { AppNavHost() }

        composeTestRule.onNodeWithText("Reports").performClick()
        openHistoryFromReport(reportNumber)
        composeTestRule.onNodeWithText("History").assertIsDisplayed()

        // The accessible action returns to Home through the navigation callback.
        composeTestRule.onNodeWithContentDescription("Navigate to Home").performClick()

        // Verify back to Home
        composeTestRule.onNodeWithText("OnionAI").assertIsDisplayed()
    }

    private fun createReportableInspection(): String {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as OnionAIApplication
        return runBlocking {
            val id = app.appModule.inspectionRepository.createInspection()
            check(app.appModule.inspectionRepository.updateInspectionStatus(id, INSPECTION_STATUS_COMPLETED))
            app.appModule.reportsRepository.ensureCompletedReports()
            app.appModule.reportsRepository.observeReports()
                .first { reports -> reports.any { it.inspectionId == id } }
                .first { it.inspectionId == id }
                .reportNumber
        }
    }

    private fun openHistoryFromReport(reportNumber: String) {
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule.onAllNodesWithText(reportNumber).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(reportNumber).performClick()
        composeTestRule.onNodeWithContentDescription("Next report page").performClick()
        composeTestRule.onNodeWithTag("report_history_link").performClick()
    }
}
