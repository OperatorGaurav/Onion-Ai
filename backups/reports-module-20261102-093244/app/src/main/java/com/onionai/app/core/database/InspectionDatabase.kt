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
    entities = [InspectionRecord::class, CaptureRecord::class],
    version = 1,
    exportSchema = false
)
abstract class InspectionDatabase : RoomDatabase() {
    abstract fun inspectionDao(): InspectionDao
}
