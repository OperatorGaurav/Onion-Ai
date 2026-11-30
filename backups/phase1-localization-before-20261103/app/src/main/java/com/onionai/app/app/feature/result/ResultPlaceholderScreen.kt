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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onionai.app.ui.theme.OnionAITheme
import com.onionai.app.ui.theme.onionAIColorScheme

@Composable
fun ResultPlaceholderScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
    ) {
        TopAppBar(
            title = { Text("Result", fontWeight = FontWeight.Bold) },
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
                    text = "Grade: MEDIUM",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = onionAIColorScheme().onPrimaryContainer
                )
                Text(
                    text = "85% compliance",
                    fontSize = 18.sp,
                    color = onionAIColorScheme().onPrimaryContainer
                )
                Text(
                    text = "Policy: AGMARK_Onion_Grade_A v1.0.0",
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
                    text = "OBSERVATIONS",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = onionAIColorScheme().primary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ObservationRow("Sample Count", "12")
                    ObservationRow("Avg Diameter", "68 mm ± 4 mm")
                    ObservationRow("Size Range", "52–81 mm")
                    ObservationRow("Sprouts", "2 onions (15% area) ⚠")
                    ObservationRow("Rot", "0 detected")
                    ObservationRow("Mechanical Damage", "1 (3%)")
                    ObservationRow("Skin Defects", "3 (8%)")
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
                    text = "DECISION",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = onionAIColorScheme().primary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DecisionRow("✓", "Size within Medium range")
                    DecisionRow("✓", "No rot detected")
                    DecisionRow("⚠", "Sprouts exceed 10% threshold")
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
                    text = "EXPLANATION & FLAGS",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = onionAIColorScheme().error
                )

                Text(
                    text = "⚠ Manual Review Recommended:\n• Sprout detection confidence 0.62\n• Calibration uncertainty ±4 mm",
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
                    Text("View Full Report (Phase 10)", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(modifier = Modifier.size(16.dp))

        Text(
            text = "Analysis placeholder — AI inference coming in Phase 5+",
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
