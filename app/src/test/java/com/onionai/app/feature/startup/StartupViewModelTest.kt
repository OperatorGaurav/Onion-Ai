package com.onionai.app.feature.startup

import com.onionai.app.core.database.CaptureRecord
import com.onionai.app.core.database.InspectionRepository
import com.onionai.app.core.database.InspectionSummary
import com.onionai.app.core.database.InspectionWithCaptures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class StartupViewModelTest {
    @Test
    fun firstInstallRunsOneContinuousIntroBeforeReadingRoom() = runBlocking {
        val preferences = FakePreferences(flowOf(false))
        val repository = TestRepository { flowOf(emptyList()) }
        val viewModel = StartupViewModel(preferences, repository, this)

        val intro = awaitState(viewModel) { it is StartupState.IntroductionInProgress }
        assertEquals(IntroductionStage.INTRODUCTION, (intro as StartupState.IntroductionInProgress).stage)
        assertEquals(0, repository.readCount)
        assertEquals(0, preferences.completionWrites)
    }

    @Test
    fun completedPreferenceSkipsIntroAndLoadsExistingInspections() = runBlocking {
        val room = MutableSharedFlow<List<InspectionSummary>>(replay = 1)
        val preferences = FakePreferences(flowOf(true))
        val repository = TestRepository { room }
        val viewModel = StartupViewModel(preferences, repository, this)

        val waiting = awaitState(viewModel) { it is StartupState.WaitingForReadiness }
        assertTrue((waiting as StartupState.WaitingForReadiness).introCompleted)
        assertEquals(0, preferences.completionWrites)
        room.emit(emptyList())
        val ready = awaitReady(viewModel)
        assertTrue(ready.introCompleted)
        assertTrue(ready.initialInspections.isEmpty())
        assertEquals(1, repository.readCount)
    }

    @Test
    fun finishingTheSixSecondTimelinePersistsPreferenceThenLoadsRoom() = runBlocking {
        val preferences = FakePreferences(flowOf(false))
        val repository = TestRepository { flowOf(emptyList()) }
        val viewModel = StartupViewModel(preferences, repository, this)
        awaitState(viewModel) { it is StartupState.IntroductionInProgress }

        viewModel.advanceIntroduction(IntroductionStage.INTRODUCTION)

        val ready = awaitReady(viewModel)
        assertTrue(ready.introCompleted)
        assertEquals(1, preferences.completionWrites)
        assertEquals(1, repository.readCount)
    }

    @Test
    fun skippingIntroPersistsCompletionOnlyOnce() = runBlocking {
        val preferences = FakePreferences(flowOf(false))
        val viewModel = StartupViewModel(preferences, TestRepository { flowOf(emptyList()) }, this)
        awaitState(viewModel) { it is StartupState.IntroductionInProgress }

        viewModel.skipIntroduction()
        viewModel.skipIntroduction()

        assertTrue(awaitReady(viewModel).introCompleted)
        assertEquals(1, preferences.completionWrites)
    }

    @Test
    fun preferenceReadFailureShowsRetryableStartupError() = runBlocking {
        var attempts = 0
        val preferences = object : StartupPreferences {
            override val introCompleted: Flow<Boolean> = flow {
                attempts++
                if (attempts == 1) throw IOException("DataStore unavailable")
                emit(true)
            }
            override suspend fun markIntroCompleted() = Unit
        }
        val repository = TestRepository { flowOf(emptyList()) }
        val viewModel = StartupViewModel(preferences, repository, this)

        assertTrue((awaitState(viewModel) { it is StartupState.Error } as StartupState.Error).cause is IOException)
        viewModel.retry()
        assertTrue(awaitReady(viewModel).introCompleted)
        assertEquals(2, attempts)
    }

    @Test
    fun completionWriteFailureKeepsIntroRecoverableAndRetrySucceeds() = runBlocking {
        val preferences = FakePreferences(flowOf(false), failFirstWrite = true)
        val repository = TestRepository { flowOf(emptyList()) }
        val viewModel = StartupViewModel(preferences, repository, this)
        awaitState(viewModel) { it is StartupState.IntroductionInProgress }

        viewModel.advanceIntroduction(IntroductionStage.INTRODUCTION)
        val error = awaitState(viewModel) { it is StartupState.IntroductionCompletionError }
            as StartupState.IntroductionCompletionError
        assertEquals(IntroductionStage.INTRODUCTION, error.stage)
        assertEquals(0, repository.readCount)

        viewModel.retryIntroductionCompletion()
        assertTrue(awaitReady(viewModel).introCompleted)
        assertEquals(2, preferences.completionWrites)
        assertEquals(1, repository.readCount)
    }

    @Test
    fun readinessFailureCanBeRetriedWithoutReplayingCompletedIntro() = runBlocking {
        var reads = 0
        val repository = TestRepository {
            reads++
            if (reads == 1) flow { throw IOException("Room unavailable") }
            else flowOf(emptyList())
        }
        val viewModel = StartupViewModel(FakePreferences(flowOf(true)), repository, this)

        val error = awaitState(viewModel) { it is StartupState.Error } as StartupState.Error
        assertTrue(error.cause is IOException)
        viewModel.retry()
        assertTrue(awaitReady(viewModel).introCompleted)
        assertEquals(2, repository.readCount)
    }

    private suspend fun awaitReady(viewModel: StartupViewModel): StartupState.Ready =
        awaitState(viewModel) { it is StartupState.Ready } as StartupState.Ready

    private suspend fun awaitState(
        viewModel: StartupViewModel,
        predicate: (StartupState) -> Boolean
    ): StartupState = withTimeout(5_000) { viewModel.state.first(predicate) }

    private class FakePreferences(
        override val introCompleted: Flow<Boolean>,
        private val failFirstWrite: Boolean = false
    ) : StartupPreferences {
        var completionWrites = 0
        override suspend fun markIntroCompleted() {
            completionWrites++
            if (failFirstWrite && completionWrites == 1) throw IOException("DataStore write failed")
        }
    }

    private class TestRepository(
        private val inspectionFlow: () -> Flow<List<InspectionSummary>>
    ) : InspectionRepository {
        var readCount = 0
        override fun observeInspections(): Flow<List<InspectionSummary>> {
            readCount++
            return inspectionFlow()
        }
        override fun observeInspection(inspectionId: String): Flow<InspectionWithCaptures?> = error("Not used")
        override suspend fun createInspection(): String = error("Not used")
        override suspend fun saveCapture(capture: CaptureRecord): Boolean = error("Not used")
        override suspend fun updateInspectionStatus(inspectionId: String, status: String): Boolean = error("Not used")
        override suspend fun getInspection(inspectionId: String): InspectionWithCaptures? = error("Not used")
    }
}
