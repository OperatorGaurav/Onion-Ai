package com.onionai.app.core.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.UUID

interface InspectionRepository {
    fun observeInspections(): Flow<List<InspectionSummary>>
    fun observeInspection(inspectionId: String): Flow<InspectionWithCaptures?>
    suspend fun createInspection(): String
    suspend fun saveCapture(capture: CaptureRecord): Boolean
    suspend fun updateInspectionStatus(inspectionId: String, status: String): Boolean
    suspend fun getInspection(inspectionId: String): InspectionWithCaptures?
}

class RoomInspectionRepository(private val dao: InspectionDao) : InspectionRepository {
    override fun observeInspections(): Flow<List<InspectionSummary>> =
        dao.observeSummaries().flowOn(Dispatchers.IO)

    override fun observeInspection(inspectionId: String): Flow<InspectionWithCaptures?> =
        dao.observeInspectionWithCaptures(inspectionId).flowOn(Dispatchers.IO)

    override suspend fun createInspection(): String = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString()
        dao.insertInspection(
            InspectionRecord(
                id = id,
                createdAtMillis = System.currentTimeMillis(),
                status = INSPECTION_STATUS_IN_PROGRESS
            )
        )
        id
    }

    override suspend fun saveCapture(capture: CaptureRecord): Boolean = withContext(Dispatchers.IO) {
        dao.insertCaptureIfInProgress(
            id = capture.id,
            inspectionId = capture.inspectionId,
            filePath = capture.filePath,
            capturedAtMillis = capture.capturedAtMillis,
            width = capture.width,
            height = capture.height,
            exifRotationDegrees = capture.exifRotationDegrees,
            inProgressStatus = INSPECTION_STATUS_IN_PROGRESS
        )
        dao.captureExists(capture.id)
    }

    override suspend fun updateInspectionStatus(inspectionId: String, status: String): Boolean =
        withContext(Dispatchers.IO) {
            require(status == INSPECTION_STATUS_COMPLETED || status == INSPECTION_STATUS_ABANDONED) {
                "Only completion or abandonment can be set from the active state"
            }
            if (status == INSPECTION_STATUS_COMPLETED) {
                dao.completeInspectionWithReport(inspectionId, System.currentTimeMillis())
            } else {
                dao.updateStatusIfInProgress(inspectionId, INSPECTION_STATUS_IN_PROGRESS, status) == 1
            }
    }

    override suspend fun getInspection(inspectionId: String): InspectionWithCaptures? =
        withContext(Dispatchers.IO) { dao.getInspectionWithCaptures(inspectionId) }
}

const val INSPECTION_STATUS_IN_PROGRESS = "IN_PROGRESS"
const val INSPECTION_STATUS_COMPLETED = "COMPLETED"
const val INSPECTION_STATUS_ABANDONED = "ABANDONED"
