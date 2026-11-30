package com.onionai.app.feature.scan

import com.onionai.app.FakeInspectionRepository
import com.onionai.app.core.database.CaptureRecord
import com.onionai.app.core.database.INSPECTION_STATUS_ABANDONED
import com.onionai.app.core.database.INSPECTION_STATUS_COMPLETED
import com.onionai.app.core.database.INSPECTION_STATUS_IN_PROGRESS
import com.onionai.app.core.database.toCapturedImage
import com.onionai.app.core.localization.UiError
import kotlinx.coroutines.runBlocking
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

class ScanViewModelTest {
    @Test
    fun failedCaptureDeletesPartialFileAndPreservesSuccessfulSessionState() = runBlocking {
        val repository = FakeInspectionRepository()
        val inspectionId = repository.createInspection()
        val viewModel = ScanViewModel(repository, inspectionId)
        val successfulCapture = CapturedImage(
            id = "saved-image",
            filePath = "/private/saved-image.jpg",
            capturedAtMillis = 1234L,
            width = 640,
            height = 480,
            exifRotationDegrees = 0
        )
        viewModel.persistCapture(successfulCapture)
        val partialFile = File.createTempFile("onionai-partial-", ".jpg")
        partialFile.writeBytes(byteArrayOf(1, 2, 3))

        viewModel.failCapture(partialFile)

        assertFalse("Incomplete image should be deleted", partialFile.exists())
        assertEquals("Failure must not change successful capture count", 1, viewModel.captures.size)
        assertEquals(listOf(successfulCapture), viewModel.captures)
        assertEquals(1, repository.getInspection(inspectionId)?.captures?.size)
        assertNotNull("Failure should be exposed as an error state", viewModel.captureErrorMessage)
        assertEquals(
            UiError.CAPTURE_FAILED,
            viewModel.captureErrorMessage
        )
    }

    @Test
    fun failedMetadataInsertDoesNotIncreaseSuccessfulCaptureCount() = runBlocking {
        val repository = FakeInspectionRepository()
        val inspectionId = repository.createInspection()
        val viewModel = ScanViewModel(repository, inspectionId)
        val capture = CapturedImage("capture-1", "/capture.jpg", 1234L, 640, 480, 0)
        repository.failCaptureInsert = true

        try {
            viewModel.persistCapture(capture)
            throw AssertionError("Expected metadata persistence to fail")
        } catch (_: IllegalStateException) {
            // The scan UI catches this error, removes the newly written file, and reports it.
        }

        assertEquals(0, viewModel.captures.size)
        assertEquals(0, repository.getInspection(inspectionId)?.captures?.size)
    }

    @Test
    fun completionPersistsAndPreventsFurtherCaptures() = runBlocking {
        val repository = FakeInspectionRepository()
        val inspectionId = repository.createInspection()
        val viewModel = ScanViewModel(repository, inspectionId)
        viewModel.updateInspection(repository.getInspection(inspectionId))

        assertEquals(true, viewModel.completeInspection())
        assertEquals(INSPECTION_STATUS_COMPLETED, repository.getInspection(inspectionId)?.inspection?.status)
        assertEquals(false, repository.saveCapture(CaptureRecord("late", inspectionId, "/late.jpg", 2L, 1, 1, 0)))
        assertEquals(0, repository.getInspection(inspectionId)?.captures?.size)
    }

    @Test
    fun abandonmentPersistsAndKeepsExistingCapturesReviewable() = runBlocking {
        val repository = FakeInspectionRepository()
        val inspectionId = repository.createInspection()
        val capture = CaptureRecord("saved", inspectionId, "/saved.jpg", 1L, 640, 480, 90)
        repository.saveCapture(capture)
        val viewModel = ScanViewModel(repository, inspectionId)
        viewModel.updateInspection(repository.getInspection(inspectionId))

        assertEquals(true, viewModel.abandonInspection())
        val saved = repository.getInspection(inspectionId)!!
        assertEquals(INSPECTION_STATUS_ABANDONED, saved.inspection.status)
        assertEquals(listOf(capture), saved.captures)
        assertEquals(listOf(capture.toCapturedImage()), viewModel.captures)
        assertEquals(false, repository.saveCapture(CaptureRecord("late", inspectionId, "/late.jpg", 2L, 1, 1, 0)))
        assertEquals(1, repository.getInspection(inspectionId)?.captures?.size)
    }

    @Test
    fun statusUpdateFailureDoesNotReportCompletion() = runBlocking {
        val repository = FakeInspectionRepository()
        val inspectionId = repository.createInspection()
        val viewModel = ScanViewModel(repository, inspectionId)
        viewModel.updateInspection(repository.getInspection(inspectionId))
        repository.failStatusUpdate = true

        assertEquals(false, viewModel.completeInspection())
        assertEquals(INSPECTION_STATUS_IN_PROGRESS, repository.getInspection(inspectionId)?.inspection?.status)
        assertNotNull(viewModel.statusErrorMessage)
        assertEquals(false, viewModel.isInspectionReadOnly)
        assertEquals(true, viewModel.isInspectionInProgress)
    }

    @Test
    fun inProgressInspectionCanResumeAndAcceptCaptures() = runBlocking {
        val repository = FakeInspectionRepository()
        val inspectionId = repository.createInspection()
        val viewModel = ScanViewModel(repository, inspectionId)
        viewModel.updateInspection(repository.getInspection(inspectionId))

        assertEquals(true, viewModel.isInspectionInProgress)
        assertEquals(false, viewModel.isInspectionReadOnly)
        viewModel.persistCapture(CapturedImage("resume", "/resume.jpg", 3L, 2, 3, 0))
        assertEquals(1, repository.getInspection(inspectionId)?.captures?.size)
    }
}
