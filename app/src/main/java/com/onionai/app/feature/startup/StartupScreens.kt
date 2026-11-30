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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.onionai.app.R
import com.onionai.app.core.localization.UiError
import com.onionai.app.ui.theme.OnionAITheme

@Composable
fun StartupLoadingScreen() {
    val loadingDescription = stringResource(R.string.startup_loading_description)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorResource(R.color.onionai_startup_background))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            modifier = Modifier
                .size(36.dp)
                .semantics { contentDescription = loadingDescription },
            color = Color(0xFF3DDC84),
            trackColor = Color.White.copy(alpha = 0.16f)
        )
    }
}

@Composable
fun StartupErrorScreen(error: UiError, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorResource(R.color.onionai_startup_background))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.startup_unable_to_prepare), style = MaterialTheme.typography.titleLarge, color = Color.White)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(error.messageRes), color = Color.White)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
    }
}

@Preview(name = "Startup · Loading", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable
private fun StartupLoadingPreview() {
    OnionAITheme(darkTheme = true, dynamicColor = false) { StartupLoadingScreen() }
}

@Preview(name = "Startup · Error", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable
private fun StartupErrorPreview() {
    OnionAITheme(darkTheme = true, dynamicColor = false) {
        StartupErrorScreen(UiError.STARTUP_DATA_LOAD, onRetry = {})
    }
}
