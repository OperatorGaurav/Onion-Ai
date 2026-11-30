package com.onionai.app.feature.startup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.view.WindowCompat
import com.onionai.app.OnionAIApplication
import com.onionai.app.di.AppViewModelFactory
import com.onionai.app.navigation.AppNavHost

@Composable
fun StartupRoot() {
    val app = LocalContext.current.applicationContext as OnionAIApplication
    val startupViewModel: StartupViewModel = viewModel(
        factory = AppViewModelFactory(app.appModule)
    )
    val state by startupViewModel.state.collectAsState()
    val view = LocalView.current
    val lightSurface = MaterialTheme.colorScheme.background.luminance() > 0.5f

    SideEffect {
        val window = (view.context as android.app.Activity).window
        val isStartupSurface = state !is StartupState.Ready
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !isStartupSurface && lightSurface
            isAppearanceLightNavigationBars = !isStartupSurface && lightSurface
        }
    }

    StartupContent(
        state = state,
        onRetry = startupViewModel::retry,
        onAdvanceIntroduction = startupViewModel::advanceIntroduction,
        onSkipIntroduction = startupViewModel::skipIntroduction,
        onRetryIntroCompletion = startupViewModel::retryIntroductionCompletion,
        appContent = { initialInspections ->
            AppNavHost(initialInspections, onReplayIntroduction = startupViewModel::replayIntroduction)
        }
    )
}

@Composable
fun StartupContent(
    state: StartupState,
    onRetry: () -> Unit,
    onAdvanceIntroduction: (IntroductionStage) -> Unit = {},
    onSkipIntroduction: () -> Unit = {},
    onRetryIntroCompletion: () -> Unit = {},
    autoAdvanceIntroduction: Boolean = true,
    appContent: @Composable (List<com.onionai.app.core.database.InspectionSummary>) -> Unit
) {
    when (state) {
        StartupState.CheckingPreference -> StartupLoadingScreen()
        is StartupState.IntroductionInProgress -> StartupIntroductionScreen(
            stage = state.stage,
            completionError = null,
            isCompleting = false,
            onAdvance = onAdvanceIntroduction,
            onSkip = onSkipIntroduction,
            onRetryCompletion = onRetryIntroCompletion,
            autoAdvance = autoAdvanceIntroduction
        )
        is StartupState.CompletingIntroduction -> StartupIntroductionScreen(
            stage = state.stage,
            completionError = null,
            isCompleting = true,
            onAdvance = onAdvanceIntroduction,
            onSkip = onSkipIntroduction,
            onRetryCompletion = onRetryIntroCompletion,
            autoAdvance = autoAdvanceIntroduction
        )
        is StartupState.IntroductionCompletionError -> StartupIntroductionScreen(
            stage = state.stage,
            completionError = state.error,
            isCompleting = false,
            onAdvance = onAdvanceIntroduction,
            onSkip = onSkipIntroduction,
            onRetryCompletion = onRetryIntroCompletion,
            autoAdvance = autoAdvanceIntroduction
        )
        is StartupState.WaitingForReadiness -> StartupLoadingScreen()
        is StartupState.Ready -> appContent(state.initialInspections)
        is StartupState.Error -> StartupErrorScreen(state.error, onRetry)
    }
}
