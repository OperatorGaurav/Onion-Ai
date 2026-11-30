package com.onionai.app.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onionai.app.core.database.NotificationRecord
import com.onionai.app.core.database.NotificationsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class NotificationViewModel(private val repository: NotificationsRepository) : ViewModel() {
    val notifications = repository.observeNotifications().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
    val unreadCount = repository.observeUnreadCount().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        0
    )

    suspend fun markRead(id: String, isRead: Boolean) = repository.markRead(id, isRead)
    suspend fun markAllRead() = repository.markAllRead()
    suspend fun delete(notification: NotificationRecord) = repository.delete(notification.id)
    suspend fun clearAll() = repository.deleteAll()
    suspend fun restore(notification: NotificationRecord) = repository.restore(notification)
}
