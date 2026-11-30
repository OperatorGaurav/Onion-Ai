package com.onionai.app.feature.startup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.onionai.app.R

@Composable
fun StartupLoadingScreen(message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorResource(R.color.onionai_splash_background))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnionMark()
        Spacer(Modifier.height(24.dp))
        Text(message, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary)
        Spacer(Modifier.height(20.dp))
        CircularProgressIndicator(
            modifier = Modifier
                .size(36.dp)
                .semantics { contentDescription = "Loading local inspection data" },
            color = MaterialTheme.colorScheme.tertiary,
            trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
        )
    }
}

@Composable
fun StartupErrorScreen(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorResource(R.color.onionai_splash_background))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OnionMark()
        Spacer(Modifier.height(24.dp))
        Text("Unable to prepare OnionAI", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary)
        Spacer(Modifier.height(12.dp))
        Text(message, color = MaterialTheme.colorScheme.onPrimary)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRetry) { Text("Retry") }
    }
}

@Composable
private fun OnionMark() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.Image(
            painter = painterResource(R.drawable.ic_splash_onion),
            contentDescription = "OnionAI onion mark",
            modifier = Modifier.size(80.dp)
        )
        Text(
            text = "OnionAI",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}
