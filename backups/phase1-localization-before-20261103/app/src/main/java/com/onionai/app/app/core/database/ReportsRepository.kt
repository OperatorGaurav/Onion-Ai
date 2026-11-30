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

class RoomReportsRepository(private val dao: InspectionDao) : ReportsRepository {
    override suspend fun ensureCompletedReports() = withContext(Dispatchers.IO) { dao.ensureReportsForCompletedInspections() }
    override fun observeReports(): Flow<List<ReportRecord>> = dao.observeReports().flowOn(Dispatchers.IO)
    override suspend fun getReport(id: String): ReportRecord? = withContext(Dispatchers.IO) { dao.getReport(id) }

    override suspend fun update(report: ReportRecord): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(report.reportNumber.isNotBlank()) { "Report number is required" }
            check(!dao.reportNumberExists(report.reportNumber.trim(), report.id)) { "That report number is already in use" }
            check(dao.updateReport(report.id, report.reportNumber.trim(), report.lotId.trim(), report.operator.trim(), report.remarks.trim()) == 1)
        }
    }

    override suspend fun delete(ids: List<String>) = withContext(Dispatchers.IO) { dao.deleteReports(ids); Unit }
    override suspend fun deleteAll() = withContext(Dispatchers.IO) { dao.deleteAllReports(); Unit }
}

/** Called only after the inspection transitions from IN_PROGRESS to COMPLETED. Unique source key prevents duplicates. */
suspend fun InspectionDao.createReportForCompletedInspection(inspectionId: String, generatedAtMillis: Long = System.currentTimeMillis()) {
    val number = nextReportNumber().toString().padStart(5, '0')
    insertReport(ReportRecord(UUID.randomUUID().toString(), inspectionId, "OAI-$number", generatedAtMillis,
        inspectionAtMillis = inspectionCreatedAt(inspectionId) ?: generatedAtMillis))
}
