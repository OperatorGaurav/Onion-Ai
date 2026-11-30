package com.onionai.app.core.database

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

interface NotificationsRepository {
    fun observeNotifications(): Flow<List<NotificationRecord>>
    fun observeUnreadCount(): Flow<Int>
    suspend fun markRead(id: String, isRead: Boolean)
    suspend fun markAllRead()
    suspend fun delete(id: String)
    suspend fun deleteAll()
    suspend fun restore(notification: NotificationRecord)
}

class RoomNotificationsRepository(private val dao: InspectionDao) : NotificationsRepository {
    override fun observeNotifications(): Flow<List<NotificationRecord>> =
        dao.observeNotifications().flowOn(Dispatchers.IO)

    override fun observeUnreadCount(): Flow<Int> =
        dao.observeUnreadNotificationCount().flowOn(Dispatchers.IO)

    override suspend fun markRead(id: String, isRead: Boolean) = withContext(Dispatchers.IO) {
        dao.setNotificationRead(id, isRead)
        Unit
    }

    override suspend fun markAllRead() = withContext(Dispatchers.IO) {
        dao.markAllNotificationsRead()
        Unit
    }

    override suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        dao.deleteNotification(id)
        Unit
    }

    override suspend fun deleteAll() = withContext(Dispatchers.IO) {
        dao.deleteAllNotifications()
        Unit
    }

    override suspend fun restore(notification: NotificationRecord) = withContext(Dispatchers.IO) {
        dao.insertNotification(notification)
        Unit
    }
}
