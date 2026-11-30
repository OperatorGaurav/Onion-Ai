package com.onionai.app

import com.onionai.app.core.database.CaptureRecord
import com.onionai.app.core.database.INSPECTION_STATUS_IN_PROGRESS
import com.onionai.app.core.database.INSPECTION_STATUS_COMPLETED
import com.onionai.app.core.database.INSPECTION_STATUS_ABANDONED
import com.onionai.app.core.database.InspectionRecord
import com.onionai.app.core.database.InspectionRepository
import com.onionai.app.core.database.InspectionSummary
import com.onionai.app.core.database.InspectionWithCaptures
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID

internal class FakeInspectionRepository : InspectionRepository {
    private val records = linkedMapOf<String, InspectionWithCaptures>()
    private val summaries = MutableStateFlow<List<InspectionSummary>>(emptyList())
    private val inspections = mutableMapOf<String, MutableStateFlow<InspectionWithCaptures?>>()
    var failCaptureInsert = false
    var failStatusUpdate = false

    override fun observeInspections(): Flow<List<InspectionSummary>> = summaries

    override fun observeInspection(inspectionId: String): Flow<InspectionWithCaptures?> =
        inspections.getOrPut(inspectionId) { MutableStateFlow(records[inspectionId]) }

    override suspend fun createInspection(): String {
        val id = UUID.randomUUID().toString()
        records[id] = InspectionWithCaptures(
            InspectionRecord(id, System.currentTimeMillis(), INSPECTION_STATUS_IN_PROGRESS),
            emptyList()
        )
        publish(id)
        return id
    }

    override suspend fun saveCapture(capture: CaptureRecord): Boolean {
        check(!failCaptureInsert) { "Simulated capture metadata write failure" }
        val inspection = checkNotNull(records[capture.inspectionId]) { "Inspection does not exist" }
        if (inspection.inspection.status != INSPECTION_STATUS_IN_PROGRESS) return false
        records[capture.inspectionId] = inspection.copy(captures = inspection.captures + capture)
        publish(capture.inspectionId)
        return true
    }

    override suspend fun updateInspectionStatus(inspectionId: String, status: String): Boolean {
        check(!failStatusUpdate) { "Simulated inspection status update failure" }
        require(status == INSPECTION_STATUS_COMPLETED || status == INSPECTION_STATUS_ABANDONED)
        val inspection = records[inspectionId] ?: return false
        if (inspection.inspection.status != INSPECTION_STATUS_IN_PROGRESS) return false
        records[inspectionId] = inspection.copy(inspection = inspection.inspection.copy(status = status))
        publish(inspectionId)
        return true
    }

    override suspend fun getInspection(inspectionId: String): InspectionWithCaptures? = records[inspectionId]

    private fun publish(inspectionId: String) {
        val record = records.getValue(inspectionId)
        inspections.getOrPut(inspectionId) { MutableStateFlow(record) }.value = record
        summaries.value = records.values
            .map { InspectionSummary(it.inspection.id, it.inspection.createdAtMillis, it.inspection.status, it.captures.size) }
            .sortedByDescending { it.createdAtMillis }
    }
}
