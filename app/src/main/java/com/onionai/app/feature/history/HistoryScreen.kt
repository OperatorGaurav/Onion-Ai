@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.onionai.app.feature.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onionai.app.core.database.InspectionSummary
import com.onionai.app.R
import com.onionai.app.ui.theme.onionAIColorScheme
import com.onionai.app.ui.theme.OnionAITheme
import java.text.DateFormat
import java.util.Date

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onNavigateToHome: () -> Unit,
    onInspectionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val inspections by viewModel.inspections.collectAsState(initial = emptyList())

    HistoryContent(inspections, onNavigateToHome, onInspectionClick, modifier)
}

@Composable
private fun HistoryContent(
    inspections: List<InspectionSummary>,
    onNavigateToHome: () -> Unit,
    onInspectionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.history_title), fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(
                    onClick = onNavigateToHome,
                    modifier = Modifier.semantics { contentDescription = context.getString(R.string.nav_home_accessibility) }
                ) { Text("←", fontSize = 24.sp) }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = onionAIColorScheme().primaryContainer
            )
        )

        if (inspections.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = stringResource(R.string.history_empty_title), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.history_empty_body),
                    fontSize = 16.sp,
                    color = onionAIColorScheme().onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(inspections, key = { it.id }) { inspection ->
                    InspectionItem(inspection, onClick = { onInspectionClick(inspection.id) })
                }
            }
        }
    }
}

@Composable
private fun InspectionItem(inspection: InspectionSummary, onClick: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val statusRes = when (inspection.status) {
        "IN_PROGRESS" -> R.string.status_in_progress
        "COMPLETED" -> R.string.status_completed
        "ABANDONED" -> R.string.status_abandoned
        else -> R.string.status_in_progress
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics { contentDescription = context.getString(R.string.history_open_inspection, inspection.id) },
        colors = CardDefaults.cardColors(containerColor = onionAIColorScheme().surfaceContainer)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(inspection.id, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    formatInspectionDate(inspection.createdAtMillis, locale),
                    fontSize = 14.sp,
                    color = onionAIColorScheme().onSurfaceVariant
                )
                Text(
                    context.getString(R.string.history_capture_count_ungraded, java.text.NumberFormat.getIntegerInstance(locale).format(inspection.captureCount)),
                    fontSize = 14.sp,
                    color = onionAIColorScheme().onSurfaceVariant
                )
            }
            Text(
                stringResource(statusRes),
                fontSize = 12.sp,
                color = onionAIColorScheme().onSurfaceVariant
            )
        }
    }
}

private fun formatInspectionDate(timestampMillis: Long, locale: java.util.Locale): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(timestampMillis))

@Preview(name = "History · Empty", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable
private fun HistoryEmptyPreview() {
    OnionAITheme(dynamicColor = false) {
        HistoryContent(emptyList(), onNavigateToHome = {}, onInspectionClick = {})
    }
}

@Preview(name = "History · Saved inspections", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable
private fun HistoryPopulatedPreview() {
    OnionAITheme(dynamicColor = false) {
        HistoryContent(
            listOf(
                InspectionSummary("inspection-2026-10-31", 1_793_424_000_000L, "IN_PROGRESS", 3),
                InspectionSummary("inspection-2026-10-30", 1_793_337_600_000L, "COMPLETED", 5),
                InspectionSummary("inspection-2026-10-29", 1_793_251_200_000L, "ABANDONED", 1)
            ),
            onNavigateToHome = {},
            onInspectionClick = {}
        )
    }
}
