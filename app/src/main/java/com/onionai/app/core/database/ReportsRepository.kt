package com.onionai.app.core.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.UUID

interface ReportsRepository {
    suspend fun ensureCompletedReports()
    fun observeReports(): Flow<List<ReportRecord>>
    suspend fun getReport(id: String): ReportRecord?
    suspend fun update(report: ReportRecord): Result<Unit>
    suspend fun delete(ids: List<String>)
    suspend fun deleteAll()
}

enum class ReportUpdateError { NUMBER_REQUIRED, NUMBER_IN_USE, UPDATE_FAILED }

class ReportUpdateException(val error: ReportUpdateError) : RuntimeException()

class RoomReportsRepository(private val dao: InspectionDao) : ReportsRepository {
    override suspend fun ensureCompletedReports() = withContext(Dispatchers.IO) { dao.ensureReportsForCompletedInspections() }
    override fun observeReports(): Flow<List<ReportRecord>> = dao.observeReports().flowOn(Dispatchers.IO)
    override suspend fun getReport(id: String): ReportRecord? = withContext(Dispatchers.IO) { dao.getReport(id) }

    override suspend fun update(report: ReportRecord): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (report.reportNumber.isBlank()) throw ReportUpdateException(ReportUpdateError.NUMBER_REQUIRED)
            if (dao.reportNumberExists(report.reportNumber.trim(), report.id)) {
                throw ReportUpdateException(ReportUpdateError.NUMBER_IN_USE)
            }
            if (dao.updateReport(report.id, report.reportNumber.trim(), report.lotId.trim(), report.operator.trim(), report.remarks.trim()) != 1) {
                throw ReportUpdateException(ReportUpdateError.UPDATE_FAILED)
            }
        }
    }

    override suspend fun delete(ids: List<String>) = withContext(Dispatchers.IO) { dao.deleteReports(ids); Unit }
    override suspend fun deleteAll() = withContext(Dispatchers.IO) { dao.deleteAllReports(); Unit }
}

/** Called only after the inspection transitions from IN_PROGRESS to COMPLETED. Unique source key prevents duplicates. */
suspend fun InspectionDao.createReportForCompletedInspection(
    inspectionId: String,
    generatedAtMillis: Long = System.currentTimeMillis(),
    notify: Boolean = false
) {
    val number = nextReportNumber().toString().padStart(5, '0')
    val report = ReportRecord(UUID.randomUUID().toString(), inspectionId, "OAI-$number", generatedAtMillis,
        inspectionAtMillis = inspectionCreatedAt(inspectionId) ?: generatedAtMillis)
    val inserted = insertReport(report) != -1L
    if (notify) {
        insertNotification(NotificationRecord(
            id = UUID.randomUUID().toString(),
            type = NOTIFICATION_INSPECTION_COMPLETED,
            createdAtMillis = generatedAtMillis,
            inspectionId = inspectionId,
            eventKey = "inspection:$inspectionId:completed"
        ))
        if (inserted) insertNotification(NotificationRecord(
            id = UUID.randomUUID().toString(),
            type = NOTIFICATION_REPORT_GENERATED,
            createdAtMillis = generatedAtMillis,
            inspectionId = inspectionId,
            eventKey = "inspection:$inspectionId:report"
        ))
    }
}
