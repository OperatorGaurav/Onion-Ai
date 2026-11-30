@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.onionai.app.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onionai.app.R
import com.onionai.app.core.database.InspectionSummary
import com.onionai.app.ui.theme.OnionAITheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val Ivory = Color(0xFFFAF8F1)
private val Forest = Color(0xFF0B5E3B)
private val DeepForest = Color(0xFF063E2A)
private val FreshGreen = Color(0xFF6DBB72)
private val PaleGreen = Color(0xFFEAF4E2)
private val Ink = Color(0xFF17231F)
private val Muted = Color(0xFF65716B)

@Composable
fun HomeScreen(
    onNewInspectionClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onReplayIntroduction: () -> Unit = {},
    modifier: Modifier = Modifier,
    recentInspections: List<InspectionSummary> = emptyList(),
    isStartingInspection: Boolean = false,
    startErrorMessage: String? = null,
    onResumeInspectionClick: (String) -> Unit = {},
    onReportsClick: () -> Unit = onHistoryClick,
    onGuideClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    var showInspectionChoices by remember { mutableStateOf(false) }
    var headerMessage by remember { mutableStateOf<String?>(null) }
    val unfinished = recentInspections.firstOrNull { it.status == "IN_PROGRESS" }
    val today = LocalDate.now()
    val completedToday = recentInspections.count { summary ->
        summary.status == "COMPLETED" &&
            Instant.ofEpochMilli(summary.createdAtMillis).atZone(ZoneId.systemDefault()).toLocalDate() == today
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Ivory,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            HomeBottomNavigation(
                selected = "Home",
                onHome = {}, onReports = onReportsClick, onGuide = onGuideClick, onSettings = onSettingsClick
            )
        }
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp).padding(top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically { it / 5 }) {
                Column(verticalArrangement = Arrangement.spacedBy(17.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.intro_onion_logo),
                            contentDescription = "OnionAI logo",
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text("OnionAI", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Forest)
                            Text("AI-Powered Onion Quality Assessment", fontSize = 11.sp, color = Muted)
                        }
                        HeaderIcon(Icons.Default.Notifications, "Notifications") { headerMessage = "Notifications are not available yet." }
                        Spacer(Modifier.width(7.dp))
                        HeaderIcon(Icons.Default.Person, "Profile") { headerMessage = "Profile settings are not available yet." }
                    }

                    Box(Modifier.fillMaxWidth().heightIn(min = 142.dp)) {
                        // Soft rolling field bands sit behind the greeting and onion art.
                        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(64.dp)) {
                            Box(Modifier.weight(1f).fillMaxWidth().background(PaleGreen, RoundedCornerShape(topStart = 70.dp, topEnd = 18.dp)))
                            Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFFDCEBD1), RoundedCornerShape(topStart = 24.dp, topEnd = 90.dp)))
                        }
                        Column(Modifier.align(Alignment.TopStart).padding(top = 4.dp).fillMaxWidth(0.60f)) {
                            Text("Hello, Harsh! 👋", fontSize = 25.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(Modifier.height(6.dp))
                            Text("Assess onion quality, anywhere offline.", fontSize = 14.sp, lineHeight = 19.sp, color = Muted)
                        }
                        Image(
                            painter = painterResource(R.drawable.intro_feed_3_red_and_cut),
                            contentDescription = "Whole and cut red onions",
                            modifier = Modifier.align(Alignment.BottomEnd).width(146.dp).height(121.dp).clip(RoundedCornerShape(18.dp)),
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.BottomCenter
                        )
                    }
                }
            }

            AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically { it / 7 }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Today’s dashboard", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Row(
                        Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).background(Color.White).padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Metric("Inspections", completedToday.toString(), "completed · started today", Modifier.weight(1f))
                        Box(Modifier.width(1.dp).height(54.dp).background(Color(0xFFE7ECE7)))
                        Metric("Total weight", "— kg", "not recorded", Modifier.weight(1f))
                    }
                }
            }

            Card(
                onClick = { showInspectionChoices = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 178.dp).shadow(9.dp, RoundedCornerShape(27.dp)),
                shape = RoundedCornerShape(27.dp),
                colors = CardDefaults.cardColors(containerColor = DeepForest)
            ) {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF147449), DeepForest)))) {
                    // Lightweight agricultural line work as a restrained card highlight.
                    Box(Modifier.align(Alignment.BottomEnd).size(170.dp).offset(x = 35.dp, y = 48.dp).background(FreshGreen.copy(alpha = .13f), CircleShape))
                    Column(Modifier.fillMaxWidth().padding(21.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(Modifier.size(48.dp), shape = RoundedCornerShape(15.dp), color = Color.White.copy(alpha = .15f)) {
                                Box(contentAlignment = Alignment.Center) { InspectionCameraIcon(Modifier.size(25.dp), Color.White) }
                            }
                            Spacer(Modifier.width(13.dp))
                            Text("Inspection", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowForward, "Open inspection options", tint = Color.White, modifier = Modifier.size(23.dp))
                        }
                        Text("Start a new inspection or resume a previous one.", fontSize = 14.sp, lineHeight = 20.sp, color = Color.White.copy(alpha = .88f))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(if (unfinished != null) "Continue your field work" else "Ready when you are", fontSize = 12.sp, color = Color(0xFFC8E8C6), fontWeight = FontWeight.Medium)
                            Box(Modifier.size(6.dp).background(FreshGreen, CircleShape))
                        }
                    }
                }
            }
            startErrorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            TextButton(onClick = onReplayIntroduction, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Replay introduction", color = Muted) }
        }
    }

    if (showInspectionChoices) {
        ModalBottomSheet(onDismissRequest = { showInspectionChoices = false }, containerColor = Ivory) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Inspection", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                if (unfinished != null) {
                    Text("An unfinished inspection is saved on this device.", color = Muted)
                    Button(onClick = { showInspectionChoices = false; onResumeInspectionClick(unfinished.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp)) {
                        Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("Resume inspection")
                    }
                } else {
                    Text("No unfinished inspection. Start a new session when you’re ready.", color = Muted)
                }
                OutlinedButton(
                    onClick = { showInspectionChoices = false; onNewInspectionClick() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp), enabled = !isStartingInspection
                ) { if (isStartingInspection) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Start new inspection") } }
            }
        }
    }
    headerMessage?.let { message ->
        AlertDialog(onDismissRequest = { headerMessage = null }, confirmButton = { TextButton(onClick = { headerMessage = null }) { Text("OK") } }, text = { Text(message) })
    }
}

@Composable
private fun HeaderIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(modifier = Modifier.size(43.dp).shadow(3.dp, CircleShape).clickable(onClick = onClick), shape = CircleShape, color = Color.White) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = label, tint = Forest, modifier = Modifier.size(21.dp)) }
    }
}

@Composable
private fun Metric(label: String, value: String, caption: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, fontSize = 12.sp, color = Muted, fontWeight = FontWeight.Medium)
        Text(value, fontSize = 24.sp, color = Forest, fontWeight = FontWeight.Bold)
        Text(caption, fontSize = 11.sp, color = Muted)
    }
}

@Composable
private fun InspectionCameraIcon(modifier: Modifier = Modifier, tint: Color) {
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        drawRoundRect(tint, topLeft = androidx.compose.ui.geometry.Offset(size.width * .08f, size.height * .27f), size = androidx.compose.ui.geometry.Size(size.width * .84f, size.height * .62f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(stroke * 2), style = Stroke(stroke))
        drawRoundRect(tint, topLeft = androidx.compose.ui.geometry.Offset(size.width * .30f, size.height * .13f), size = androidx.compose.ui.geometry.Size(size.width * .30f, size.height * .17f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(stroke), style = Stroke(stroke))
        drawCircle(tint, radius = size.minDimension * .15f, center = androidx.compose.ui.geometry.Offset(size.width * .50f, size.height * .58f), style = Stroke(stroke))
        drawCircle(tint, radius = stroke * .75f, center = androidx.compose.ui.geometry.Offset(size.width * .78f, size.height * .42f))
    }
}

@Composable
fun HomeBottomNavigation(selected: String, onHome: () -> Unit, onReports: () -> Unit, onGuide: () -> Unit, onSettings: () -> Unit) {
    NavigationBar(containerColor = Color.White, tonalElevation = 8.dp, windowInsets = WindowInsets.navigationBars) {
        val items = listOf(
            Triple("Home", Icons.Default.Home, onHome), Triple("Reports", Icons.Default.List, onReports),
            Triple("Guide & Help", Icons.Default.Info, onGuide), Triple("Settings", Icons.Default.Settings, onSettings)
        )
        items.forEach { (label, icon, action) ->
            NavigationBarItem(
                selected = selected == label,
                onClick = action,
                icon = { Icon(icon, contentDescription = null) },
                label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                alwaysShowLabel = true,
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Forest,
                    selectedTextColor = Forest,
                    indicatorColor = PaleGreen,
                    unselectedIconColor = Muted,
                    unselectedTextColor = Muted
                )
            )
        }
    }
}

@Composable
fun HomeDestinationPlaceholder(title: String, message: String, selected: String, onHome: () -> Unit, onReports: () -> Unit, onGuide: () -> Unit, onSettings: () -> Unit, onHistory: (() -> Unit)? = null) {
    Scaffold(containerColor = Ivory, bottomBar = { HomeBottomNavigation(selected, onHome, onReports, onGuide, onSettings) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontSize = 25.sp, color = Forest, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(message, color = Muted)
            if (onHistory != null) { Spacer(Modifier.height(14.dp)); OutlinedButton(onClick = onHistory) { Text("Open inspection history") } }
        }
    }
}

private fun previewInspections(status: String = "COMPLETED") = listOf(
    InspectionSummary("preview-1", System.currentTimeMillis(), status, 3),
    InspectionSummary("preview-2", System.currentTimeMillis(), "COMPLETED", 2)
)

@Preview(name = "Home · Normal", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable private fun HomeNormalPreview() { OnionAITheme(dynamicColor = false) { HomeScreen({}, {}) } }

@Preview(name = "Home · Empty day", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable private fun HomeEmptyDayPreview() { OnionAITheme(dynamicColor = false) { HomeScreen({}, {}, recentInspections = emptyList()) } }

@Preview(name = "Home · Metrics", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable private fun HomeMetricsPreview() { OnionAITheme(dynamicColor = false) { HomeScreen({}, {}, recentInspections = previewInspections()) } }

@Preview(name = "Home · Resume available", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable private fun HomeResumePreview() { OnionAITheme(dynamicColor = false) { HomeScreen({}, {}, recentInspections = previewInspections("IN_PROGRESS")) } }

@Preview(name = "Home · Compact phone", showBackground = true, device = "spec:width=360dp,height=740dp,dpi=420")
@Composable private fun HomeCompactPreview() { OnionAITheme(dynamicColor = false) { HomeScreen({}, {}) } }
