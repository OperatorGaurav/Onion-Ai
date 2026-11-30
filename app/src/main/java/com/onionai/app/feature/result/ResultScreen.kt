@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.onionai.app.feature.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onionai.app.R
import com.onionai.app.ui.theme.onionAIColorScheme
import java.text.NumberFormat

@Composable
fun ResultScreen(
    viewModel: ResultViewModel,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopAppBar(
            title = { Text(stringResource(R.string.result_title), fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = onionAIColorScheme().primaryContainer)
        )

        when (val state = viewModel.state) {
            ResultState.Loading -> {
                CircularProgressIndicator()
                Text(stringResource(R.string.result_analysing), color = onionAIColorScheme().onSurfaceVariant)
            }
            ResultState.Failed -> {
                Text(
                    stringResource(R.string.result_analysis_failed),
                    color = onionAIColorScheme().error,
                    textAlign = TextAlign.Center
                )
                Button(onClick = viewModel::analyze, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.result_retry))
                }
            }
            is ResultState.Ready -> ResultContent(state.summary)
        }

        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.result_back_home))
        }
    }
}

@Composable
private fun ResultContent(summary: AnalysisSummary) {
    val locale = LocalConfiguration.current.locales[0]
    val integer = NumberFormat.getIntegerInstance(locale)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = onionAIColorScheme().surfaceContainerHighest)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.result_ai_detections),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = onionAIColorScheme().primary
            )
            ResultRow(
                stringResource(R.string.result_photos_analysed),
                stringResource(
                    R.string.result_photos_value,
                    integer.format(summary.analyzedPhotoCount),
                    integer.format(summary.photoCount)
                )
            )
            ResultRow(stringResource(R.string.result_total_detections), integer.format(summary.totalDetections))
            summary.detectionCounts.forEach { (label, count) ->
                ResultRow(classLabel(label), integer.format(count))
            }
            summary.averageConfidence?.let { average ->
                val percent = NumberFormat.getIntegerInstance(locale).format(Math.round(average * 100))
                ResultRow(stringResource(R.string.result_avg_confidence), stringResource(R.string.result_percent, percent))
            }
        }
    }

    val needsReview = summary.totalDetections == 0 || summary.lowConfidenceCount > 0
    if (needsReview) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = onionAIColorScheme().errorContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.result_explanation_flags),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = onionAIColorScheme().error
                )
                Text(
                    text = if (summary.totalDetections == 0) {
                        stringResource(R.string.result_no_onions)
                    } else {
                        stringResource(R.string.result_low_confidence, integer.format(summary.lowConfidenceCount))
                    },
                    fontSize = 14.sp,
                    color = onionAIColorScheme().onErrorContainer
                )
            }
        }
    }

    Text(
        text = stringResource(R.string.result_ai_note),
        fontSize = 14.sp,
        color = onionAIColorScheme().onSurfaceVariant.copy(alpha = 0.7f),
        textAlign = TextAlign.Center
    )
}

@Composable
private fun classLabel(label: String): String = when (label) {
    "healthy" -> stringResource(R.string.result_class_healthy)
    "damaged" -> stringResource(R.string.result_class_damaged)
    "rotten" -> stringResource(R.string.result_class_rotten)
    "sprouted" -> stringResource(R.string.result_class_sprouted)
    else -> stringResource(R.string.result_class_other, label)
}

@Composable
private fun ResultRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, fontSize = 16.sp, color = onionAIColorScheme().onSurface)
        Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = onionAIColorScheme().onSurface)
    }
}
