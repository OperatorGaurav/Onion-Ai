package com.onionai.app.core.database

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InspectionDatabaseTest {
    @Test
    fun inspectionAndCapturesSurviveDatabaseCloseAndReopen() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val inspectionId = "test-${UUID.randomUUID()}"
        val abandonedId = "abandoned-${UUID.randomUUID()}"
        val databaseName = "${UUID.randomUUID()}.db"
        val imageFile = File(context.cacheDir, "${UUID.randomUUID()}.jpg")
        val bitmap = Bitmap.createBitmap(24, 16, Bitmap.Config.ARGB_8888)
        try {
            imageFile.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
            val first = Room.databaseBuilder(context, InspectionDatabase::class.java, databaseName).build()
            first.inspectionDao().insertInspection(InspectionRecord(inspectionId, 1234L, "IN_PROGRESS"))
            val firstRepository = RoomInspectionRepository(first.inspectionDao())
            assertTrue(firstRepository.saveCapture(
                CaptureRecord("capture-1", inspectionId, imageFile.absolutePath, 1500L, 24, 16, 0)
            ))
            assertTrue(firstRepository.saveCapture(
                CaptureRecord("capture-2", inspectionId, imageFile.absolutePath, 1700L, 16, 24, 90)
            ))
            assertEquals(2, first.inspectionDao().observeSummaries().first().single().captureCount)
            assertTrue(firstRepository.updateInspectionStatus(inspectionId, INSPECTION_STATUS_COMPLETED))
            first.inspectionDao().insertInspection(
                InspectionRecord(abandonedId, 2234L, INSPECTION_STATUS_IN_PROGRESS)
            )
            assertTrue(firstRepository.updateInspectionStatus(abandonedId, INSPECTION_STATUS_ABANDONED))
            first.close()

            val reopened = Room.databaseBuilder(context, InspectionDatabase::class.java, databaseName).build()
            try {
                val saved = reopened.inspectionDao().getInspectionWithCaptures(inspectionId)
                assertNotNull(saved)
                assertEquals(1234L, saved!!.inspection.createdAtMillis)
                assertEquals(INSPECTION_STATUS_COMPLETED, saved.inspection.status)
                assertEquals(2, saved.captures.size)
                assertEquals(1500L, saved.captures[0].capturedAtMillis)
                assertEquals(24, saved.captures[0].width)
                assertEquals(16, saved.captures[0].height)
                assertEquals(0, saved.captures[0].exifRotationDegrees)
                assertEquals(1700L, saved.captures[1].capturedAtMillis)
                assertEquals(90, saved.captures[1].exifRotationDegrees)
                assertTrue(saved.captures.all { it.filePath == imageFile.absolutePath })
                assertNotNull(BitmapFactory.decodeFile(saved.captures.first().filePath))
                assertEquals(
                    INSPECTION_STATUS_ABANDONED,
                    reopened.inspectionDao().getInspectionWithCaptures(abandonedId)?.inspection?.status
                )
                assertEquals(
                    false,
                    RoomInspectionRepository(reopened.inspectionDao()).saveCapture(
                        CaptureRecord("late", inspectionId, imageFile.absolutePath, 1800L, 24, 16, 0)
                    )
                )
                assertEquals(
                    false,
                    RoomInspectionRepository(reopened.inspectionDao()).saveCapture(
                        CaptureRecord("late-abandoned", abandonedId, imageFile.absolutePath, 1800L, 24, 16, 0)
                    )
                )
                assertEquals(2, reopened.inspectionDao().getInspectionWithCaptures(inspectionId)?.captures?.size)
                assertEquals(0, reopened.inspectionDao().getInspectionWithCaptures(abandonedId)?.captures?.size)
            } finally {
                reopened.close()
            }
        } finally {
            bitmap.recycle()
            imageFile.delete()
            context.deleteDatabase(databaseName)
        }
    }
}
