package com.onionai.app.feature.scan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.onionai.app.core.database.CaptureRecord
import com.onionai.app.core.database.InspectionRepository
import com.onionai.app.core.database.InspectionWithCaptures
import com.onionai.app.core.database.INSPECTION_STATUS_ABANDONED
import com.onionai.app.core.database.INSPECTION_STATUS_COMPLETED
import com.onionai.app.core.database.INSPECTION_STATUS_IN_PROGRESS
import com.onionai.app.core.database.toCapturedImage
import java.io.File
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/** A saved capture; dimensions are encoded pixels and EXIF rotation is clockwise. */
data class CapturedImage(
    val id: String,
    val filePath: String,
    val capturedAtMillis: Long,
    val width: Int,
    val height: Int,
    val exifRotationDegrees: Int
)

class ScanViewModel(
    private val repository: InspectionRepository,
    val sessionId: String
) : ViewModel() {
    var captures by mutableStateOf<List<CapturedImage>>(emptyList())
        private set

    var isInspectionLoaded by mutableStateOf(false)
        private set

    var inspectionMissing by mutableStateOf(false)
        private set

    var captureErrorMessage by mutableStateOf<String?>(null)
        private set

    var inspectionStatus by mutableStateOf<String?>(null)
        private set

    var statusErrorMessage by mutableStateOf<String?>(null)
        private set

    val isInspectionInProgress: Boolean
        get() = isInspectionLoaded && !inspectionMissing && inspectionStatus == INSPECTION_STATUS_IN_PROGRESS

    val isInspectionReadOnly: Boolean
        get() = isInspectionLoaded && !inspectionMissing && inspectionStatus != INSPECTION_STATUS_IN_PROGRESS

    fun observeInspection(): Flow<InspectionWithCaptures?> = repository.observeInspection(sessionId)

    fun updateInspection(inspection: InspectionWithCaptures?) {
        isInspectionLoaded = true
        inspectionMissing = inspection == null
        if (inspection != null) {
            inspectionStatus = inspection.inspection.status
            captures = inspection.captures.map(CaptureRecord::toCapturedImage)
        } else {
            inspectionStatus = null
        }
    }

    suspend fun persistCapture(capture: CapturedImage) {
        val saved = repository.saveCapture(
            CaptureRecord(
                id = capture.id,
                inspectionId = sessionId,
                filePath = capture.filePath,
                capturedAtMillis = capture.capturedAtMillis,
                width = capture.width,
                height = capture.height,
                exifRotationDegrees = capture.exifRotationDegrees
            )
        )
        check(saved) { "This inspection is no longer in progress, so the capture was not saved." }
        captures = (captures.filterNot { it.id == capture.id } + capture)
            .sortedBy { it.capturedAtMillis }
        captureErrorMessage = null
    }

    suspend fun completeInspection(): Boolean = updateStatus(INSPECTION_STATUS_COMPLETED)

    suspend fun abandonInspection(): Boolean = updateStatus(INSPECTION_STATUS_ABANDONED)

    private suspend fun updateStatus(newStatus: String): Boolean {
        statusErrorMessage = null
        if (!isInspectionInProgress) {
            statusErrorMessage = "This inspection is not in progress and cannot be changed."
            return false
        }
        return try {
            if (!repository.updateInspectionStatus(sessionId, newStatus)) {
                statusErrorMessage = "The inspection status was not changed. Reopen it and try again."
                false
            } else {
                inspectionStatus = newStatus
                true
            }
        } catch (_: Exception) {
            statusErrorMessage = "Could not update the inspection status. It remains available in History."
            false
        }
    }

    fun clearCaptureError() {
        captureErrorMessage = null
    }

    fun failCapture(
        outputFile: File?,
        message: String = "Image capture failed. Check the camera and try again."
    ) {
        outputFile?.delete()
        captureErrorMessage = message
    }
}
