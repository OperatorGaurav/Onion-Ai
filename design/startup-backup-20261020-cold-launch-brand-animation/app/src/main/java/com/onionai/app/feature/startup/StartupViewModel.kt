package com.onionai.app.feature.startup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onionai.app.core.database.InspectionRepository
import com.onionai.app.core.database.InspectionSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface StartupState {
    data object ReadingPreference : StartupState
    data class IntroductionInProgress(val stage: IntroductionStage) : StartupState
    data class CompletingIntroduction(val stage: IntroductionStage) : StartupState
    data class IntroductionCompletionError(
        val stage: IntroductionStage,
        val cause: Throwable
    ) : StartupState
    data class WaitingForReadiness(val introCompleted: Boolean) : StartupState
    data class Ready(
        val introCompleted: Boolean,
        val initialInspections: List<InspectionSummary>
    ) : StartupState
    data class Error(val message: String, val cause: Throwable) : StartupState
}

/** Reads onboarding state and waits for Room's first successful history emission once per process. */
class StartupViewModel(
    private val startupPreferences: StartupPreferences,
    private val inspectionRepository: InspectionRepository,
    private val testScope: CoroutineScope? = null
) : ViewModel() {
    private val _state = MutableStateFlow<StartupState>(StartupState.ReadingPreference)
    val state: StateFlow<StartupState> = _state.asStateFlow()
    private var startupJob: Job? = null

    init {
        start()
    }

    fun retry() = start()

    /** Advances only the stage the UI currently displays; stale or repeated callbacks are ignored. */
    fun advanceIntroduction(expectedStage: IntroductionStage) {
        val current = _state.value as? StartupState.IntroductionInProgress ?: return
        if (current.stage != expectedStage) return
        val nextStage = expectedStage.next()
        if (nextStage == null) {
            completeIntroduction(expectedStage, retry = false)
        } else {
            _state.value = StartupState.IntroductionInProgress(nextStage)
        }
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
        if (startupJob?.isActive == true || _state.value is StartupState.Ready) return
        startupJob = (testScope ?: viewModelScope).launch {
            _state.value = StartupState.ReadingPreference
            try {
                val introCompleted = startupPreferences.introCompleted.first()
                if (!introCompleted) {
                    _state.value = StartupState.IntroductionInProgress(IntroductionStage.FEED_ONE)
                } else {
                    awaitReadiness()
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: Exception) {
                _state.value = StartupState.Error(
                    message = "OnionAI couldn't load its local startup data. Check device storage and retry.",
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
        if (!allowed || startupJob?.isActive == true) return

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
                    message = "OnionAI couldn't load its local startup data. Check device storage and retry.",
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
