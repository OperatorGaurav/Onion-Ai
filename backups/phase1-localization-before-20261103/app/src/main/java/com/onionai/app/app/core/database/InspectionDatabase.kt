package com.onionai.app.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "inspections")
data class InspectionRecord(
    @PrimaryKey val id: String,
    val createdAtMillis: Long,
    val status: String
)

@Entity(
    tableName = "captures",
    foreignKeys = [
        ForeignKey(
            entity = InspectionRecord::class,
            parentColumns = ["id"],
            childColumns = ["inspectionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("inspectionId")]
)
data class CaptureRecord(
    @PrimaryKey val id: String,
    val inspectionId: String,
    val filePath: String,
    val capturedAtMillis: Long,
    val width: Int,
    val height: Int,
    val exifRotationDegrees: Int
)

@Entity(tableName = "reports", indices = [Index(value = ["inspectionId"], unique = true)])
data class ReportRecord(
    @PrimaryKey val id: String,
    val inspectionId: String,
    val reportNumber: String,
    val generatedAtMillis: Long,
    val inspectionAtMillis: Long = generatedAtMillis,
    val lotId: String = "",
    val operator: String = "",
    val remarks: String = "",
    val policyVersion: String = "Not recorded"
)

data class ReportSummary(
    val id: String,
    val inspectionId: String,
    val reportNumber: String,
    val generatedAtMillis: Long,
    val lotId: String,
    val operator: String,
    val remarks: String,
    val policyVersion: String,
    val inspectionCreatedAtMillis: Long,
    val captureCount: Int
)

data class InspectionSummary(
    val id: String,
    val createdAtMillis: Long,
    val status: String,
    val captureCount: Int
)

data class InspectionWithCaptures(
    @Embedded val inspection: InspectionRecord,
    @Relation(parentColumn = "id", entityColumn = "inspectionId")
    val captures: List<CaptureRecord>
)

@Dao
interface InspectionDao {
    @Query("SELECT * FROM reports ORDER BY generatedAtMillis DESC")
    fun observeReports(): Flow<List<ReportRecord>>

    @Query("SELECT * FROM reports WHERE id = :id")
    suspend fun getReport(id: String): ReportRecord?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReport(report: ReportRecord): Long

    @Query("UPDATE reports SET reportNumber = :number, lotId = :lotId, operator = :operator, remarks = :remarks WHERE id = :id")
    suspend fun updateReport(id: String, number: String, lotId: String, operator: String, remarks: String): Int

    @Query("SELECT EXISTS(SELECT 1 FROM reports WHERE lower(reportNumber) = lower(:number) AND id != :exceptId)")
    suspend fun reportNumberExists(number: String, exceptId: String): Boolean

    @Query("DELETE FROM reports WHERE id IN (:ids)")
    suspend fun deleteReports(ids: List<String>): Int

    @Query("DELETE FROM reports")
    suspend fun deleteAllReports(): Int

    @Query("SELECT COALESCE(MAX(CAST(substr(reportNumber, 5) AS INTEGER)), 0) + 1 FROM reports WHERE reportNumber LIKE 'OAI-%'")
    suspend fun nextReportNumber(): Int

    @Query("SELECT id FROM inspections WHERE status = 'COMPLETED'")
    suspend fun completedInspectionIds(): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM reports WHERE inspectionId = :inspectionId)")
    suspend fun hasReportForInspection(inspectionId: String): Boolean

    @Transaction
    suspend fun ensureReportsForCompletedInspections() {
        completedInspectionIds().forEach { id ->
            if (!hasReportForInspection(id)) createReportForCompletedInspection(id)
        }
    }

    @Query("SELECT createdAtMillis FROM inspections WHERE id = :inspectionId")
    suspend fun inspectionCreatedAt(inspectionId: String): Long?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInspection(inspection: InspectionRecord)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCapture(capture: CaptureRecord)

    @Query(
        """INSERT INTO captures (id, inspectionId, filePath, capturedAtMillis, width, height, exifRotationDegrees)
            SELECT :id, :inspectionId, :filePath, :capturedAtMillis, :width, :height, :exifRotationDegrees
            WHERE EXISTS (
                SELECT 1 FROM inspections WHERE id = :inspectionId AND status = :inProgressStatus
            )"""
    )
    suspend fun insertCaptureIfInProgress(
        id: String,
        inspectionId: String,
        filePath: String,
        capturedAtMillis: Long,
        width: Int,
        height: Int,
        exifRotationDegrees: Int,
        inProgressStatus: String
    )

    @Query("SELECT EXISTS(SELECT 1 FROM captures WHERE id = :captureId)")
    suspend fun captureExists(captureId: String): Boolean

    @Query(
        "UPDATE inspections SET status = :newStatus " +
            "WHERE id = :inspectionId AND status = :inProgressStatus"
    )
    suspend fun updateStatusIfInProgress(
        inspectionId: String,
        inProgressStatus: String,
        newStatus: String
    ): Int

    @Transaction
    suspend fun completeInspectionWithReport(inspectionId: String, completedAtMillis: Long): Boolean {
        val changed = updateStatusIfInProgress(inspectionId, INSPECTION_STATUS_IN_PROGRESS, INSPECTION_STATUS_COMPLETED)
        if (changed == 1) createReportForCompletedInspection(inspectionId, completedAtMillis)
        return changed == 1
    }

    @Query(
        """SELECT i.id, i.createdAtMillis, i.status,
            (SELECT COUNT(*) FROM captures c WHERE c.inspectionId = i.id) AS captureCount
            FROM inspections i ORDER BY i.createdAtMillis DESC"""
    )
    fun observeSummaries(): Flow<List<InspectionSummary>>

    @Transaction
    @Query("SELECT * FROM inspections WHERE id = :inspectionId")
    fun observeInspectionWithCaptures(inspectionId: String): Flow<InspectionWithCaptures?>

    @Transaction
    @Query("SELECT * FROM inspections WHERE id = :inspectionId")
    suspend fun getInspectionWithCaptures(inspectionId: String): InspectionWithCaptures?
}

@Database(
    entities = [InspectionRecord::class, CaptureRecord::class, ReportRecord::class],
    version = 2,
    exportSchema = false
)
abstract class InspectionDatabase : RoomDatabase() {
    abstract fun inspectionDao(): InspectionDao
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS reports (id TEXT NOT NULL, inspectionId TEXT NOT NULL, reportNumber TEXT NOT NULL, generatedAtMillis INTEGER NOT NULL, lotId TEXT NOT NULL, operator TEXT NOT NULL, remarks TEXT NOT NULL, policyVersion TEXT NOT NULL, inspectionAtMillis INTEGER NOT NULL, PRIMARY KEY(id))")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_reports_inspectionId ON reports(inspectionId)")
    }
}
