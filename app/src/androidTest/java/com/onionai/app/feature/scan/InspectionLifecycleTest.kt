package com.onionai.app.feature.scan

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.onionai.app.core.database.CaptureRecord
import com.onionai.app.core.database.INSPECTION_STATUS_ABANDONED
import com.onionai.app.core.database.INSPECTION_STATUS_COMPLETED
import com.onionai.app.core.database.INSPECTION_STATUS_IN_PROGRESS
import com.onionai.app.core.database.InspectionDatabase
import com.onionai.app.core.database.InspectionRecord
import com.onionai.app.core.database.RoomInspectionRepository
import com.onionai.app.ui.theme.OnionAITheme
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InspectionLifecycleTest {
    @get:Rule val composeRule = createComposeRule()
    private lateinit var database: InspectionDatabase
    private lateinit var repository: RoomInspectionRepository
    private lateinit var imageFile: File

    @Before
    fun setUp() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.grantRuntimePermission(
            instrumentation.targetContext.packageName,
            Manifest.permission.CAMERA
        )
        val context = instrumentation.targetContext
        database = Room.inMemoryDatabaseBuilder(context, InspectionDatabase::class.java).build()
        repository = RoomInspectionRepository(database.inspectionDao())
        val inspectionId = "lifecycle-${UUID.randomUUID()}"
        database.inspectionDao().insertInspection(
            InspectionRecord(inspectionId, 1000L, INSPECTION_STATUS_IN_PROGRESS)
        )
        imageFile = File(context.cacheDir, "$inspectionId.jpg")
        val bitmap = Bitmap.createBitmap(32, 24, Bitmap.Config.ARGB_8888)
        imageFile.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        bitmap.recycle()
        assertTrue("The test capture must be a nonempty image file", imageFile.isFile && imageFile.length() > 0L)
        val decodedFixture = BitmapFactory.decodeFile(imageFile.absolutePath)
        assertTrue("The saved test capture must decode", decodedFixture != null)
        decodedFixture?.recycle()
        assertTrue(
            repository.saveCapture(
                CaptureRecord("capture-$inspectionId", inspectionId, imageFile.absolutePath, 1200L, 32, 24, 0)
            )
        )
    }

    @After
    fun tearDown() {
        database.close()
        imageFile.delete()
    }

    @Test
    fun cancellingAbandonmentPreservesActiveInspectionAndConfirmationKeepsReviewAvailable() {
        val historyBefore = runBlocking { repository.observeInspections().first() }
        val inspectionId = runBlocking { database.inspectionDao().observeSummaries().first().single().id }
        val viewModel = ScanViewModel(repository, inspectionId)
        var navigatedAway = false
        composeRule.setContent {
            OnionAITheme {
                ScanPlaceholderScreen(viewModel, onInspectionClosed = { navigatedAway = true })
            }
        }

        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithText("Live camera preview active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("abandon_inspection").performClick()
        composeRule.onNodeWithText("Saved images and metadata will be kept. This inspection will become read-only.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(
            INSPECTION_STATUS_IN_PROGRESS,
            runBlocking { repository.getInspection(inspectionId)?.inspection?.status }
        )
        assertTrue("Cancel must not navigate away", !navigatedAway)
        assertTrue("The active inspection remains in history", historyBefore.single().status == INSPECTION_STATUS_IN_PROGRESS)

        composeRule.onNodeWithTag("abandon_inspection").performClick()
        composeRule.onNodeWithTag("confirm_abandon").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Abandoned · read-only review").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue("Successful abandonment returns through the supplied callback", navigatedAway)
        assertEquals(
            INSPECTION_STATUS_ABANDONED,
            runBlocking { repository.getInspection(inspectionId)?.inspection?.status }
        )
        val savedInspection = runBlocking { repository.getInspection(inspectionId) }
        assertEquals(1, savedInspection?.captures?.size)
        val savedCapture = requireNotNull(savedInspection?.captures?.single())
        assertEquals(inspectionId, savedCapture.inspectionId)
        assertEquals(imageFile.absolutePath, savedCapture.filePath)
        assertTrue(File(savedCapture.filePath).isFile)
        composeRule.onAllNodesWithText("Finish Inspection").fetchSemanticsNodes().also { assertTrue(it.isEmpty()) }
        composeRule.onAllNodesWithText("Abandon Inspection").fetchSemanticsNodes().also { assertTrue(it.isEmpty()) }
        composeRule.onAllNodesWithText("Capture photo").fetchSemanticsNodes().also { assertTrue(it.isEmpty()) }

        composeRule.onNodeWithText("Review 1", substring = true).performClick()
        composeRule.onNodeWithText("Captured image").assertIsDisplayed()
        waitForDisplayedReviewImage()
        composeRule.onNodeWithContentDescription("Captured inspection image").assertIsDisplayed()
        composeRule.onNodeWithText("32 × 24 · 0° rotation").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun finishingInspectionPersistsBeforeReturningAndLeavesImagesReviewable() {
        val inspectionId = runBlocking { database.inspectionDao().observeSummaries().first().single().id }
        val viewModel = ScanViewModel(repository, inspectionId)
        var navigatedAway = false
        composeRule.setContent {
            OnionAITheme {
                ScanPlaceholderScreen(viewModel, onInspectionClosed = { navigatedAway = true })
            }
        }

        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithText("Live camera preview active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("finish_inspection").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("Completed · read-only review").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(
            INSPECTION_STATUS_COMPLETED,
            runBlocking { repository.getInspection(inspectionId)?.inspection?.status }
        )
        assertTrue("Completion callback runs only after the status update", navigatedAway)
        val savedInspection = runBlocking { repository.getInspection(inspectionId) }
        assertEquals(1, savedInspection?.captures?.size)
        val savedCapture = requireNotNull(savedInspection?.captures?.single())
        assertEquals(inspectionId, savedCapture.inspectionId)
        assertEquals(imageFile.absolutePath, savedCapture.filePath)
        assertTrue(File(savedCapture.filePath).isFile)
        assertTrue(BitmapFactory.decodeFile(savedCapture.filePath)?.let { decoded ->
            decoded.recycle()
            true
        } == true)
        composeRule.onNodeWithText("Review 1", substring = true).performClick()
        composeRule.onNodeWithText("Captured image").assertIsDisplayed()
        waitForDisplayedReviewImage()
        composeRule.onNodeWithContentDescription("Captured inspection image").assertIsDisplayed()
    }

    private fun waitForDisplayedReviewImage() {
        try {
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithContentDescription("Captured inspection image")
                    .fetchSemanticsNodes().isNotEmpty()
            }
        } catch (failure: Throwable) {
            val loadingNodes = composeRule.onAllNodesWithText("Loading image…", useUnmergedTree = true)
                .fetchSemanticsNodes().size
            val unavailableNodes = composeRule.onAllNodesWithText("Image preview unavailable.", useUnmergedTree = true)
                .fetchSemanticsNodes().size
            val imageNodes = composeRule.onAllNodesWithContentDescription(
                "Captured inspection image",
                useUnmergedTree = true
            ).fetchSemanticsNodes().size
            android.util.Log.e(
                "InspectionReviewFailure",
                "loading=$loadingNodes unavailable=$unavailableNodes displayedImage=$imageNodes"
            )
            throw failure
        }
    }
}
