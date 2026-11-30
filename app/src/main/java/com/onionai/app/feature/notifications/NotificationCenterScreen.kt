@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.onionai.app.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onionai.app.R
import com.onionai.app.core.database.NOTIFICATION_INSPECTION_COMPLETED
import com.onionai.app.core.database.NOTIFICATION_REPORT_GENERATED
import com.onionai.app.core.database.NotificationRecord
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

private val NotificationForest = Color(0xFF075B32)
private val NotificationPale = Color(0xFFEAF3D8)

@Composable
fun NotificationCenterScreen(
    viewModel: NotificationViewModel,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onReports: () -> Unit,
    onGuide: () -> Unit,
    onSettings: () -> Unit
) {
    val notifications by viewModel.notifications.collectAsState()
    val unreadCount by viewModel.unreadCount.collectAsState()
    var unreadOnly by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deletedMessage = stringResource(R.string.notifications_deleted)
    val undoLabel = stringResource(R.string.notifications_undo)
    val filtered = remember(notifications, unreadOnly) {
        if (unreadOnly) notifications.filterNot { it.isRead } else notifications
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { NotificationsBottomBar(onHome, onReports, onGuide, onSettings) }
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 18.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.notifications_back), tint = NotificationForest)
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.notifications_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = NotificationForest)
                    Text(stringResource(R.string.notifications_unread_count, unreadCount), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (notifications.isNotEmpty()) {
                    TextButton(onClick = { scope.launch { viewModel.markAllRead() } }, enabled = unreadCount > 0) {
                        Text(stringResource(R.string.notifications_mark_all_read), fontSize = 12.sp)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp)).background(NotificationPale).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NotificationCategory(
                    selected = !unreadOnly,
                    label = stringResource(R.string.notifications_tab_all),
                    modifier = Modifier.weight(1f),
                    onClick = { unreadOnly = false }
                )
                NotificationCategory(
                    selected = unreadOnly,
                    label = stringResource(R.string.notifications_tab_unread, unreadCount),
                    modifier = Modifier.weight(1f),
                    onClick = { unreadOnly = true }
                )
            }

            if (notifications.isNotEmpty()) {
                TextButton(
                    onClick = { confirmClear = true },
                    modifier = Modifier.align(Alignment.End).padding(horizontal = 12.dp),
                    enabled = notifications.isNotEmpty()
                ) { Text(stringResource(R.string.notifications_clear_all), color = MaterialTheme.colorScheme.error) }
            }

            if (filtered.isEmpty()) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(Modifier.size(112.dp).clip(CircleShape).background(NotificationPale), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = NotificationForest, modifier = Modifier.size(58.dp))
                    }
                    Text(
                        stringResource(if (unreadOnly) R.string.notifications_no_unread else R.string.notifications_empty_title),
                        Modifier.padding(top = 18.dp), style = MaterialTheme.typography.titleLarge,
                        color = NotificationForest, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                    )
                    Text(
                        stringResource(if (unreadOnly) R.string.notifications_no_unread_hint else R.string.notifications_empty_message),
                        Modifier.padding(top = 7.dp), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 7.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        NotificationCard(
                            notification = item,
                            onMarkRead = { scope.launch { viewModel.markRead(item.id, !item.isRead) } },
                            onDelete = {
                                scope.launch {
                                    viewModel.delete(item)
                                    val result = snackbarHostState.showSnackbar(
                                        message = deletedMessage,
                                        actionLabel = undoLabel,
                                        withDismissAction = true,
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) viewModel.restore(item)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.notifications_clear_title)) },
            text = { Text(stringResource(R.string.notifications_clear_message)) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; scope.launch { viewModel.clearAll() } }) {
                    Text(stringResource(R.string.notifications_clear_all), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun NotificationCategory(selected: Boolean, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.heightIn(min = 44.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = if (selected) NotificationForest else Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) Color.White else NotificationForest, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
private fun NotificationCard(notification: NotificationRecord, onMarkRead: () -> Unit, onDelete: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(notification.createdAtMillis, locale) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(notification.createdAtMillis))
    }
    val isReport = notification.type == NOTIFICATION_REPORT_GENERATED
    val icon = if (isReport) "📄" else "✅"
    val title = stringResource(if (isReport) R.string.notification_report_title else R.string.notification_inspection_title)
    val message = stringResource(if (isReport) R.string.notification_report_message else R.string.notification_inspection_message)
    val markAction = stringResource(if (notification.isRead) R.string.notifications_mark_unread else R.string.notifications_mark_read)
    val unreadDescription = stringResource(R.string.notifications_unread_indicator)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(NotificationPale), contentAlignment = Alignment.Center) {
                    Text(icon, fontSize = 22.sp)
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text(message, Modifier.padding(top = 3.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(date, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!notification.isRead) {
                    Box(Modifier.padding(top = 5.dp).size(9.dp).clip(CircleShape).background(NotificationForest).semantics { contentDescription = unreadDescription })
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onMarkRead, modifier = Modifier.heightIn(min = 44.dp)) { Text(markAction) }
                TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 44.dp)) { Text(stringResource(R.string.notifications_delete), color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun NotificationsBottomBar(onHome: () -> Unit, onReports: () -> Unit, onGuide: () -> Unit, onSettings: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 5.dp)) {
            listOf(
                Triple("⌂", R.string.nav_home, onHome),
                Triple("▤", R.string.nav_reports, onReports),
                Triple("▱", R.string.nav_guide, onGuide),
                Triple("⚙", R.string.nav_settings, onSettings)
            ).forEach { (icon, label, action) ->
                Column(
                    Modifier.weight(1f).heightIn(min = 54.dp).clickable(onClick = action),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(icon, fontSize = 23.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(label), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
