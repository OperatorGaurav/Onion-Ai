package com.onionai.app

import android.Manifest
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.onionai.app.core.database.INSPECTION_STATUS_IN_PROGRESS
import com.onionai.app.feature.startup.StartupState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class CameraLocaleRecreationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun grantCameraPermission() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.grantRuntimePermission(
            instrumentation.targetContext.packageName,
            Manifest.permission.CAMERA
        )
    }

    @Test
    fun changingLanguageDuringScanRecreatesActivityAndRestoresCameraAndInspection() {
        setLanguage("en")
        finishIntroductionIfNeeded()
        captureScreenshot("01-home-en-light")

        composeRule.onNodeWithText("Inspection").performClick()
        composeRule.onNodeWithText("Start a new inspection", ignoreCase = true).performClick()
        waitForText("Live camera preview active")

        val app = composeRule.activity.application as OnionAIApplication
        val inspectionId = runBlocking {
            app.appModule.inspectionRepository.observeInspections()
                .first { inspections -> inspections.any { it.status == INSPECTION_STATUS_IN_PROGRESS } }
                .first { it.status == INSPECTION_STATUS_IN_PROGRESS }
                .id
        }
        composeRule.onNodeWithTag("capture_count").assertTextContains(inspectionId.take(8))
        check(ContextCompat.checkSelfPermission(composeRule.activity, Manifest.permission.CAMERA) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED)

        composeRule.onNodeWithText("Capture photo").performClick()
        waitForCaptureCount(app, inspectionId, 1)
        val before = runBlocking { requireNotNull(app.appModule.inspectionRepository.getInspection(inspectionId)) }
        val originalCapture = before.captures.single()
        val originalFile = File(originalCapture.filePath)
        check(originalFile.isFile && originalFile.length() > 0L)
        val originalHash = sha256(originalFile)
        captureScreenshot("02-scan-en-light-before-locale-change")

        val oldActivity = composeRule.activity
        var oldActivityDestroyed = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_DESTROY) oldActivityDestroyed = true
        }
        oldActivity.lifecycle.addObserver(observer)
        setLanguage("hi")
        composeRule.waitUntil(20_000) {
            oldActivityDestroyed && composeRule.activity !== oldActivity
        }
        oldActivity.lifecycle.removeObserver(observer)

        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithText("लाइव कैमरा दृश्य चालू है").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("capture_count").assertTextContains(inspectionId.take(8))
        check(ContextCompat.checkSelfPermission(composeRule.activity, Manifest.permission.CAMERA) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED)

        val afterRecreation = runBlocking {
            requireNotNull(app.appModule.inspectionRepository.getInspection(inspectionId))
        }
        check(afterRecreation.inspection.id == inspectionId)
        check(afterRecreation.captures.map { it.id } == listOf(originalCapture.id))
        check(originalFile.isFile && sha256(originalFile) == originalHash)
        captureScreenshot("03-scan-hi-light-after-locale-change")

        composeRule.onNodeWithText("फ़ोटो लें").performClick()
        waitForCaptureCount(app, inspectionId, 2)
        val afterSecondCapture = runBlocking {
            requireNotNull(app.appModule.inspectionRepository.getInspection(inspectionId))
        }
        check(afterSecondCapture.captures.size == 2)
        afterSecondCapture.captures.forEach { capture ->
            val file = File(capture.filePath)
            check(file.isFile && file.length() > 0L)
            check(sha256(file).isNotBlank())
        }

        composeRule.onNodeWithText("फ़ोटो 1 देखें", substring = true).performClick()
        composeRule.onNodeWithText("ली गई फ़ोटो").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("निरीक्षण में ली गई फ़ोटो").assertIsDisplayed()
        captureScreenshot("04-capture-review-hi-light")
    }

    private fun setLanguage(languageTag: String) {
        composeRule.activityRule.scenario.onActivity {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
        }
        composeRule.waitForIdle()
    }

    private fun finishIntroductionIfNeeded() {
        val englishHome = "AI-Powered Onion Quality Assessment"
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithText(englishHome).fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Skip").performClick()
        }
        waitForText(englishHome)
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(text).assertIsDisplayed()
    }

    private fun waitForCaptureCount(app: OnionAIApplication, inspectionId: String, count: Int) {
        composeRule.waitUntil(30_000) {
            runBlocking {
                app.appModule.inspectionRepository.getInspection(inspectionId)?.captures?.size == count
            }
        }
    }

    private fun captureScreenshot(name: String) {
        val bitmap = requireNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        val output = File(
            "/sdcard/Android/media/com.onionai.app/additional_test_output/phase1/$name.png"
        )
        check(output.parentFile?.mkdirs() == true || output.parentFile?.isDirectory == true)
        output.outputStream().use { stream ->
            check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream))
        }
        bitmap.recycle()
    }

    private fun sha256(file: File): String = MessageDigest.getInstance("SHA-256")
        .digest(file.readBytes())
        .joinToString("") { byte -> "%02x".format(byte) }
}
