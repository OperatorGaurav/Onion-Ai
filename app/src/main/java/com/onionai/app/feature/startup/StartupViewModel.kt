package com.onionai.app.feature.startup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onionai.app.core.database.InspectionRepository
import com.onionai.app.core.database.InspectionSummary
import com.onionai.app.core.localization.UiError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface StartupState {
    data object CheckingPreference : StartupState
    data class IntroductionInProgress(val stage: IntroductionStage) : StartupState
    data class CompletingIntroduction(val stage: IntroductionStage) : StartupState
    data class IntroductionCompletionError(
        val stage: IntroductionStage,
        val cause: Throwable,
        val error: UiError = UiError.INTRO_SAVE
    ) : StartupState
    data class WaitingForReadiness(val introCompleted: Boolean) : StartupState
    data class Ready(
        val introCompleted: Boolean,
        val initialInspections: List<InspectionSummary>
    ) : StartupState
    data class Error(val error: UiError, val cause: Throwable) : StartupState {
        /** Keeps older preview/test callers source-compatible while the UI resolves localized text by ID. */
        constructor(legacyMessage: String, cause: Throwable) : this(UiError.STARTUP_DATA_LOAD, cause)
    }
}

/** Selects the first-launch introduction or waits for local data on later launches. */
class StartupViewModel(
    private val startupPreferences: StartupPreferences,
    private val inspectionRepository: InspectionRepository,
    private val testScope: CoroutineScope? = null
) : ViewModel() {
    private val _state = MutableStateFlow<StartupState>(StartupState.CheckingPreference)
    val state: StateFlow<StartupState> = _state.asStateFlow()
    private var startupJob: Job? = null

    init {
        start()
    }

    fun retry() = start()

    /** Replays the introduction for this session without clearing inspection data or resetting first-launch state. */
    fun replayIntroduction() {
        if (_state.value !is StartupState.Ready) return
        _state.value = StartupState.IntroductionInProgress(IntroductionStage.INTRODUCTION)
    }

    /** Advances only the stage the UI currently displays; stale or repeated callbacks are ignored. */
    fun advanceIntroduction(expectedStage: IntroductionStage) {
        val current = _state.value as? StartupState.IntroductionInProgress ?: return
        if (current.stage != expectedStage) return
        completeIntroduction(expectedStage, retry = false)
    }

    /** Skipping bypasses the remaining intro and uses the same persisted completion path. */
    fun skipIntroduction() {
        val current = _state.value as? StartupState.IntroductionInProgress ?: return
        completeIntroduction(current.stage, retry = false)
    }

    fun retryIntroductionCompletion() {
        val current = _state.value as? StartupState.IntroductionCompletionError ?: return
        completeIntroduction(current.stage, retry = true)
    }

    private fun start() {
        if (_state.value !is StartupState.Error && _state.value !is StartupState.CheckingPreference) return
        startupJob?.cancel()
        _state.value = StartupState.CheckingPreference
        startupJob = (testScope ?: viewModelScope).launch {
            try {
                if (startupPreferences.introCompleted.first()) {
                    awaitReadiness()
                } else {
                    _state.value = StartupState.IntroductionInProgress(IntroductionStage.INTRODUCTION)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: Exception) {
                _state.value = StartupState.Error(
                    error = UiError.STARTUP_DATA_LOAD,
                    cause = failure
                )
            }
        }
    }

    private fun completeIntroduction(stage: IntroductionStage, retry: Boolean) {
        val current = _state.value
        val allowed = if (retry) {
            current is StartupState.IntroductionCompletionError && current.stage == stage
        } else {
            current is StartupState.IntroductionInProgress && current.stage == stage
        }
        if (!allowed) return
        // A previous coroutine may still be unwinding after it exposed its retryable error.
        startupJob?.cancel()

        _state.value = StartupState.CompletingIntroduction(stage)
        startupJob = (testScope ?: viewModelScope).launch {
            try {
                startupPreferences.markIntroCompleted()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: Exception) {
                _state.value = StartupState.IntroductionCompletionError(stage, failure)
                return@launch
            }
            try {
                awaitReadiness()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: Exception) {
                _state.value = StartupState.Error(
                    error = UiError.STARTUP_DATA_LOAD,
                    cause = failure
                )
            }
        }
    }

    private suspend fun awaitReadiness() {
        _state.value = StartupState.WaitingForReadiness(introCompleted = true)
        val initialInspections = inspectionRepository.observeInspections().first()
        _state.value = StartupState.Ready(introCompleted = true, initialInspections)
    }
}
