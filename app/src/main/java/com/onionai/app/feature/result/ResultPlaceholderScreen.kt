@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.onionai.app.feature.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onionai.app.ui.theme.OnionAITheme
import com.onionai.app.ui.theme.onionAIColorScheme
import com.onionai.app.R

@Composable
fun ResultPlaceholderScreen(
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val integer = java.text.NumberFormat.getIntegerInstance(locale)
    val sampleCount = integer.format(12)
    val diameter = stringResource(R.string.result_value_diameter, integer.format(68), integer.format(4))
    val sizeRange = stringResource(R.string.result_value_size_range, integer.format(52), integer.format(81))
    val sprouts = stringResource(R.string.result_value_sprouts, integer.format(2), integer.format(15))
    val mechanical = stringResource(R.string.result_value_mechanical, integer.format(1), integer.format(3))
    val skin = stringResource(R.string.result_value_skin, integer.format(3), integer.format(8))
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
    ) {
        TopAppBar(
            title = { Text(stringResource(R.string.result_title), fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = onionAIColorScheme().primaryContainer)
        )

        Spacer(modifier = Modifier.size(32.dp))

        // Grade Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = onionAIColorScheme().primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.result_grade),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = onionAIColorScheme().onPrimaryContainer
                )
                Text(
                    text = stringResource(R.string.result_compliance),
                    fontSize = 18.sp,
                    color = onionAIColorScheme().onPrimaryContainer
                )
                Text(
                    text = stringResource(R.string.result_policy),
                    fontSize = 14.sp,
                    color = onionAIColorScheme().onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }

        // Observations Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = onionAIColorScheme().surfaceContainerHighest
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.result_observations),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = onionAIColorScheme().primary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObservationRow(stringResource(R.string.result_sample_count), sampleCount)
                    ObservationRow(stringResource(R.string.result_average_diameter), diameter)
                    ObservationRow(stringResource(R.string.result_size_range), sizeRange)
                    ObservationRow(stringResource(R.string.result_sprouts), sprouts)
                    ObservationRow(stringResource(R.string.result_rot), stringResource(R.string.result_value_rot, integer.format(0)))
                    ObservationRow(stringResource(R.string.result_mechanical_damage), mechanical)
                    ObservationRow(stringResource(R.string.result_skin_defects), skin)
                }
            }
        }

        // Decision Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = onionAIColorScheme().surfaceContainerHighest
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.result_decision),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = onionAIColorScheme().primary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecisionRow("✓", stringResource(R.string.result_size_medium))
                    DecisionRow("✓", stringResource(R.string.result_no_rot))
                    DecisionRow("⚠", stringResource(R.string.result_sprouts_threshold))
                }
            }
        }

        // Explanation & Flags
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = androidx.compose.material3.CardDefaults.cardColors(
                containerColor = onionAIColorScheme().errorContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.result_explanation_flags),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = onionAIColorScheme().error
                )

                Text(
                    text = stringResource(R.string.result_manual_review),
                    fontSize = 14.sp,
                    color = onionAIColorScheme().onErrorContainer
                )

                Button(
                    onClick = { /* Navigate to report in Phase 10 */ },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = onionAIColorScheme().error,
                        contentColor = onionAIColorScheme().onError
                    )
                ) {
                    Text(stringResource(R.string.result_full_report), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(modifier = Modifier.size(16.dp))

        Text(
            text = stringResource(R.string.result_placeholder),
            fontSize = 14.sp,
            color = onionAIColorScheme().onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ObservationRow(label: String, value: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 16.sp, color = onionAIColorScheme().onSurface)
        Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = onionAIColorScheme().onSurface)
    }
}

@Composable
private fun DecisionRow(icon: String, text: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(text = icon, fontSize = 18.sp)
        Text(text = text, fontSize = 16.sp, color = onionAIColorScheme().onSurface)
    }
}

@Preview(name = "Result · Placeholder", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable
private fun ResultPlaceholderPreview() {
    OnionAITheme(dynamicColor = false) { ResultPlaceholderScreen() }
}

@Preview(name = "Result · Placeholder dark", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440", uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ResultPlaceholderDarkPreview() {
    OnionAITheme(darkTheme = true, dynamicColor = false) { ResultPlaceholderScreen() }
}
