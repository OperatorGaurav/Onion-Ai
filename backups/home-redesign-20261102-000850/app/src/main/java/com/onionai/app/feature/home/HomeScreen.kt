@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.onionai.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onionai.app.core.database.InspectionSummary
import com.onionai.app.ui.theme.onionAIColorScheme
import com.onionai.app.ui.theme.OnionAITheme

private val HomeBackground = Color(0xFFF6F8F3)
private val HomeGreen = Color(0xFF1F5B3A)
private val HomeGreenLight = Color(0xFFE7F0E8)
private val OnionAmber = Color(0xFFC58A37)
private val HomeCard = Color(0xFFFFFFFF)

@Composable
fun HomeScreen(
    onNewInspectionClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onReplayIntroduction: () -> Unit = {},
    modifier: Modifier = Modifier,
    recentInspections: List<InspectionSummary> = emptyList(),
    isStartingInspection: Boolean = false,
    startErrorMessage: String? = null
) {
    val colors = onionAIColorScheme()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomeBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(17.dp),
                color = HomeGreen
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("O", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "OnionAI",
                    style = MaterialTheme.typography.headlineSmall,
                    color = HomeGreen,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "SIH 26031 - Offline-first onion grading",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(
                text = "Onion Quality Assessment",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "A simple field workflow for capturing onion inspection images offline.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = HomeGreen),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Start an inspection",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Capture images on this device and review them in your session.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )
                Button(
                    onClick = onNewInspectionClick,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    enabled = !isStartingInspection,
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = HomeGreen
                    )
                ) {
                    if (isStartingInspection) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = HomeGreen
                        )
                    } else {
                        Text("New Inspection", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        startErrorMessage?.let { message ->
            Text(message, color = colors.error, style = MaterialTheme.typography.bodyMedium)
        }

        OutlinedButton(
            onClick = onHistoryClick,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(15.dp)
        ) {
            Text("History", fontWeight = FontWeight.SemiBold)
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Offline readiness",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = HomeCard),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(shape = CircleShape, color = HomeGreenLight) {
                            Box(modifier = Modifier.padding(7.dp)) {
                                Box(Modifier.size(8.dp).background(HomeGreen, CircleShape))
                            }
                        }
                        Text(
                            text = "Status: Ready (Offline Mode)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.fillMaxWidth().height(1.dp).background(HomeBackground))
                    Text(
                        text = "Policy: AGMARK_Onion_Grade_A v1.0.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Recent inspections",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Box(Modifier.size(8.dp).background(OnionAmber, CircleShape))
            }
            Text(
                text = "Most recent inspections on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            if (recentInspections.isEmpty()) {
                Text(
                    text = "No inspections yet. Start a new inspection to begin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                recentInspections.take(3).forEach { inspection ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = HomeCard),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = inspection.id,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                text = "${formatInspectionDate(inspection.createdAtMillis)} · " +
                                    "${inspection.captureCount} capture(s) · Not graded",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                                Text(
                                    text = inspection.status.displayLabel(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Box(Modifier.size(8.dp).background(OnionAmber, CircleShape))
                        }
                    }
                }
            }
        }

        TextButton(onClick = onReplayIntroduction, modifier = Modifier.fillMaxWidth()) {
            Text("Replay first-launch animation")
        }
    }
}

private fun formatInspectionDate(timestampMillis: Long): String =
    java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT)
        .format(java.util.Date(timestampMillis))

private fun String.displayLabel(): String =
    lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase)

@Preview(name = "Home · Empty", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable
private fun HomeEmptyPreview() {
    OnionAITheme(dynamicColor = false) {
        HomeScreen(onNewInspectionClick = {}, onHistoryClick = {})
    }
}

@Preview(name = "Home · Recent inspections", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable
private fun HomeWithInspectionsPreview() {
    OnionAITheme(dynamicColor = false) {
        HomeScreen(
            onNewInspectionClick = {},
            onHistoryClick = {},
            recentInspections = listOf(
                InspectionSummary("inspection-2026-10-31", 1_793_424_000_000L, "IN_PROGRESS", 3),
                InspectionSummary("inspection-2026-10-30", 1_793_337_600_000L, "COMPLETED", 5)
            )
        )
    }
}

@Preview(name = "Home · Starting inspection", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable
private fun HomeStartingInspectionPreview() {
    OnionAITheme(dynamicColor = false) {
        HomeScreen(onNewInspectionClick = {}, onHistoryClick = {}, isStartingInspection = true)
    }
}
