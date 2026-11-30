package com.onionai.app.feature.scan

import android.Manifest
import android.media.ExifInterface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.onionai.app.OnionAIApplication
import com.onionai.app.ui.theme.OnionAITheme
import kotlinx.coroutines.runBlocking
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScanCaptureRecoveryTest {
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
    fun failedCaptureShowsErrorKeepsSessionAndAllowsSuccessfulRetry() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val targetContext = instrumentation.targetContext
        val app = targetContext.applicationContext as OnionAIApplication
        val inspectionId = runBlocking { app.appModule.inspectionRepository.createInspection() }
        val viewModel = ScanViewModel(app.appModule.inspectionRepository, inspectionId)

        composeTestRule.setContent {
            OnionAITheme {
                ScanPlaceholderScreen(viewModel = viewModel)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule.onAllNodesWithText("Live camera preview active")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Capture photo").performClick()
        composeTestRule.waitUntil(timeoutMillis = 30_000) {
            viewModel.captures.size == 1
        }

        val successfulBeforeFailure = viewModel.captures.single()
        val successfulFile = File(successfulBeforeFailure.filePath)
        assertTrue(successfulFile.isFile)
        assertTrue(successfulBeforeFailure.width > 0 && successfulBeforeFailure.height > 0)
        assertEquals(exifRotationDegrees(successfulFile), successfulBeforeFailure.exifRotationDegrees)

        val incompleteOutput = File.createTempFile("onionai-capture-failure-", ".jpg", targetContext.cacheDir)
        incompleteOutput.writeBytes(byteArrayOf(0x01, 0x02, 0x03))
        composeTestRule.runOnIdle { viewModel.failCapture(incompleteOutput) }

        composeTestRule.onNodeWithText("Image capture failed. Check the camera and try again.")
            .assertIsDisplayed()
        assertTrue("Failure handling should remove the partial output", !incompleteOutput.exists())
        assertEquals(1, viewModel.captures.size)
        assertEquals(listOf(successfulBeforeFailure), viewModel.captures)
        assertEquals(1, runBlocking {
            app.appModule.inspectionRepository.getInspection(inspectionId)?.captures?.size
        })
        composeTestRule.onAllNodesWithText("1 capture(s)", substring = true)
            .fetchSemanticsNodes().also { assertTrue("Successful count should remain one", it.isNotEmpty()) }

        composeTestRule.onNodeWithText("Capture photo").performClick()
        composeTestRule.waitUntil(timeoutMillis = 30_000) {
            viewModel.captures.size == 2
        }
        assertEquals(2, runBlocking {
            app.appModule.inspectionRepository.getInspection(inspectionId)?.captures?.size
        })
        composeTestRule.onNodeWithText("Capture 2 saved on this device.").assertIsDisplayed()
        assertTrue(
            "Successful retry should clear the failure message",
            composeTestRule.onAllNodesWithText("Image capture failed. Check the camera and try again.")
                .fetchSemanticsNodes().isEmpty()
        )
        assertEquals(successfulBeforeFailure, viewModel.captures.first())
        val retryCapture = viewModel.captures.last()
        assertNotEquals(successfulBeforeFailure.id, retryCapture.id)
        val retryFile = File(retryCapture.filePath)
        assertTrue(retryFile.isFile)
        assertTrue(retryCapture.width > 0 && retryCapture.height > 0)
        assertEquals(exifRotationDegrees(retryFile), retryCapture.exifRotationDegrees)
        composeTestRule.onAllNodesWithText("2 capture(s)", substring = true)
            .fetchSemanticsNodes().also { assertTrue("Successful retry should be counted", it.isNotEmpty()) }
    }

    private fun exifRotationDegrees(file: File): Int = when (
        ExifInterface(file.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    ) {
        ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> 90
        ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
        ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> 270
        else -> 0
    }
}
