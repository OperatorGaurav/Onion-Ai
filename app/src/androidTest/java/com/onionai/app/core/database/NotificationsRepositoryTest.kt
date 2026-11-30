package com.onionai.app.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationsRepositoryTest {
    @Test
    fun completionNotificationsSupportReadDeleteRestoreClearAndSurviveReopen() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "notifications-${UUID.randomUUID()}.db"
        val inspectionId = "inspection-${UUID.randomUUID()}"
        val first = Room.databaseBuilder(context, InspectionDatabase::class.java, databaseName).build()
        try {
            first.inspectionDao().insertInspection(InspectionRecord(inspectionId, 100L, INSPECTION_STATUS_IN_PROGRESS))
            val inspections = RoomInspectionRepository(first.inspectionDao())
            assertTrue(inspections.updateInspectionStatus(inspectionId, INSPECTION_STATUS_COMPLETED))

            val repository = RoomNotificationsRepository(first.inspectionDao())
            val created = repository.observeNotifications().first()
            assertEquals(2, created.size)
            assertEquals(2, repository.observeUnreadCount().first())

            val completed = created.single { it.type == NOTIFICATION_INSPECTION_COMPLETED }
            val reportReady = created.single { it.type == NOTIFICATION_REPORT_GENERATED }
            repository.markRead(completed.id, true)
            repository.delete(reportReady.id)
            assertEquals(1, repository.observeNotifications().first().size)
            repository.restore(reportReady)
            assertEquals(2, repository.observeNotifications().first().size)
            first.close()

            val reopened = Room.databaseBuilder(context, InspectionDatabase::class.java, databaseName).build()
            try {
                val reopenedRepository = RoomNotificationsRepository(reopened.inspectionDao())
                val persisted = reopenedRepository.observeNotifications().first()
                assertEquals(2, persisted.size)
                assertTrue(persisted.single { it.type == NOTIFICATION_INSPECTION_COMPLETED }.isRead)
                assertFalse(persisted.single { it.type == NOTIFICATION_REPORT_GENERATED }.isRead)
                assertEquals(1, reopenedRepository.observeUnreadCount().first())

                reopenedRepository.markAllRead()
                assertEquals(0, reopenedRepository.observeUnreadCount().first())
                reopenedRepository.delete(reportReady.id)
                assertEquals(completed.id, reopenedRepository.observeNotifications().first().single().id)
                reopenedRepository.deleteAll()
                assertTrue(reopenedRepository.observeNotifications().first().isEmpty())
            } finally {
                reopened.close()
            }
        } finally {
            if (first.isOpen) first.close()
            context.deleteDatabase(databaseName)
        }
    }
}
