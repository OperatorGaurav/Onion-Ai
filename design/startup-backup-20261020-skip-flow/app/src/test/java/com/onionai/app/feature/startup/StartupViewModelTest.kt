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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class StartupViewModelTest {
    @Test
    fun freshPreferenceSelectsIntroductionWithoutReadingRoomOrWritingPreference() = runBlocking {
        val preferences = FakePreferences(flowOf(false))
        val repository = TestRepository { flowOf(emptyList()) }
        val viewModel = StartupViewModel(preferences, repository, this)

        val intro = awaitState(viewModel) { it is StartupState.IntroductionInProgress }

        assertEquals(IntroductionStage.FEED_ONE, (intro as StartupState.IntroductionInProgress).stage)
        assertEquals(0, repository.readCount)
        assertEquals(0, preferences.completionWrites)
    }

    @Test
    fun laterPreferenceAndRoomEmissionsCannotCompleteAnUnfinishedIntroduction() = runBlocking {
        val preferenceValues = MutableSharedFlow<Boolean>(replay = 1)
        preferenceValues.emit(false)
        val roomEmissions = MutableSharedFlow<List<InspectionSummary>>(replay = 1)
        val preferences = FakePreferences(preferenceValues)
        val repository = TestRepository { roomEmissions }
        val viewModel = StartupViewModel(preferences, repository, this)

        val introduction = awaitState(viewModel) { it is StartupState.IntroductionInProgress }
        preferenceValues.emit(true)
        roomEmissions.emit(emptyList())
        roomEmissions.emit(emptyList())

        assertEquals(IntroductionStage.FEED_ONE, (introduction as StartupState.IntroductionInProgress).stage)
        assertEquals(introduction, viewModel.state.value)
        assertEquals(0, repository.readCount)
        assertEquals(0, preferences.completionWrites)
    }

    @Test
    fun completedIntroWaitsForFirstLocalReadBeforeBecomingReady() = runBlocking {
        val readiness = MutableSharedFlow<List<InspectionSummary>>(replay = 1)
        val preferences = FakePreferences(flowOf(true))
        val viewModel = StartupViewModel(preferences, TestRepository { readiness }, this)

        val waiting = awaitState(viewModel) { it is StartupState.WaitingForReadiness }
        assertEquals(true, (waiting as StartupState.WaitingForReadiness).introCompleted)
        assertFalse(viewModel.state.value is StartupState.Ready)

        readiness.emit(emptyList())

        val ready = awaitReady(viewModel)
        assertTrue(ready.introCompleted)
        assertTrue(ready.initialInspections.isEmpty())
    }

    @Test
    fun emptyRoomEmissionCountsAsLoadedAfterIntroCompletes() = runBlocking {
        val preferences = FakePreferences(flowOf(false))
        val repository = TestRepository { flowOf(emptyList()) }
        val viewModel = StartupViewModel(preferences, repository, this)
        awaitState(viewModel) { it is StartupState.IntroductionInProgress }

        IntroductionStage.entries.forEach { stage -> viewModel.advanceIntroduction(stage) }

        val ready = awaitReady(viewModel)
        assertTrue(ready.introCompleted)
        assertTrue(ready.initialInspections.isEmpty())
        assertEquals(1, preferences.completionWrites)
        assertEquals(1, repository.readCount)
    }

    @Test
    fun skippingAnIntermediateStageDoesNotCompleteIntroduction() = runBlocking {
        val preferences = FakePreferences(flowOf(false))
        val viewModel = StartupViewModel(preferences, TestRepository { flowOf(emptyList()) }, this)
        awaitState(viewModel) { it is StartupState.IntroductionInProgress }

        viewModel.advanceIntroduction(IntroductionStage.FEED_ONE)

        val next = viewModel.state.value as StartupState.IntroductionInProgress
        assertEquals(IntroductionStage.FEED_TWO, next.stage)
        assertEquals(0, preferences.completionWrites)
    }

    @Test
    fun skippingTheFinalStageCompletesThroughTheSamePersistedPath() = runBlocking {
        val preferences = FakePreferences(flowOf(false))
        val repository = TestRepository { flowOf(emptyList()) }
        val viewModel = StartupViewModel(preferences, repository, this)
        awaitState(viewModel) { it is StartupState.IntroductionInProgress }
        IntroductionStage.entries.dropLast(1).forEach(viewModel::advanceIntroduction)

        assertEquals(
            IntroductionStage.BRAND,
            (viewModel.state.value as StartupState.IntroductionInProgress).stage
        )
        viewModel.advanceIntroduction(IntroductionStage.BRAND)

        val ready = awaitReady(viewModel)
        assertTrue(ready.introCompleted)
        assertEquals(1, preferences.completionWrites)
        assertEquals(1, repository.readCount)
    }

    @Test
    fun rapidRepeatedStageAdvancesDoNotSkipStagesOrWriteCompletionTwice() = runBlocking {
        val preferences = FakePreferences(flowOf(false))
        val viewModel = StartupViewModel(preferences, TestRepository { flowOf(emptyList()) }, this)
        awaitState(viewModel) { it is StartupState.IntroductionInProgress }

        viewModel.advanceIntroduction(IntroductionStage.FEED_ONE)
        viewModel.advanceIntroduction(IntroductionStage.FEED_ONE)
        assertEquals(
            IntroductionStage.FEED_TWO,
            (viewModel.state.value as StartupState.IntroductionInProgress).stage
        )
        assertEquals(0, preferences.completionWrites)

        viewModel.advanceIntroduction(IntroductionStage.FEED_TWO)
        viewModel.advanceIntroduction(IntroductionStage.FEED_THREE)
        viewModel.advanceIntroduction(IntroductionStage.BRAND)
        viewModel.advanceIntroduction(IntroductionStage.BRAND)

        val ready = awaitReady(viewModel)
        assertTrue(ready.introCompleted)
        assertEquals(1, preferences.completionWrites)
    }

    @Test
    fun completionWriteFailureStaysOnStageAndRetrySucceeds() = runBlocking {
        val preferences = FakePreferences(flowOf(false), failFirstWrite = true)
        val repository = TestRepository { flowOf(emptyList()) }
        val viewModel = StartupViewModel(preferences, repository, this)
        awaitState(viewModel) { it is StartupState.IntroductionInProgress }

        IntroductionStage.entries.dropLast(1).forEach(viewModel::advanceIntroduction)
        viewModel.advanceIntroduction(IntroductionStage.BRAND)
        val error = awaitState(viewModel) { it is StartupState.IntroductionCompletionError }
            as StartupState.IntroductionCompletionError
        assertEquals(IntroductionStage.BRAND, error.stage)
        assertEquals(0, repository.readCount)

        viewModel.retryIntroductionCompletion()
        val ready = awaitReady(viewModel)
        assertTrue(ready.introCompleted)
        assertEquals(2, preferences.completionWrites)
        assertEquals(1, repository.readCount)
    }

    @Test
    fun preferenceFailureShowsRecoverableErrorWithoutMarkingIntroComplete() = runBlocking {
        val preferences = FakePreferences(flow { throw IOException("DataStore unavailable") })
        val repository = TestRepository { flowOf(emptyList()) }
        val viewModel = StartupViewModel(preferences, repository, this)

        val error = awaitState(viewModel) { it is StartupState.Error }

        assertTrue((error as StartupState.Error).message.contains("retry"))
        assertTrue(error.cause is IOException)
        assertEquals(0, preferences.completionWrites)
        assertEquals(0, repository.readCount)
    }

    @Test
    fun readinessFailureCanBeRetriedSuccessfully() = runBlocking {
        var reads = 0
        val repository = TestRepository {
            reads++
            if (reads == 1) flow { throw IOException("Room unavailable") }
            else flowOf(emptyList())
        }
        val preferences = FakePreferences(flowOf(true))
        val viewModel = StartupViewModel(preferences, repository, this)

        val error = awaitState(viewModel) { it is StartupState.Error } as StartupState.Error
        assertTrue(error.cause is IOException)
        viewModel.retry()

        val ready = awaitReady(viewModel)
        assertTrue(ready.introCompleted)
        assertEquals(2, repository.readCount)
        assertEquals(0, preferences.completionWrites)
    }

    private suspend fun awaitReady(viewModel: StartupViewModel): StartupState.Ready =
        awaitState(viewModel) { it is StartupState.Ready } as StartupState.Ready

    private suspend fun awaitState(
        viewModel: StartupViewModel,
        predicate: (StartupState) -> Boolean
    ): StartupState = withTimeout(5_000) { viewModel.state.first(predicate) }

    private class FakePreferences(
        private val values: Flow<Boolean>,
        private val failFirstWrite: Boolean = false
    ) : StartupPreferences {
        var completionWrites = 0
        override val introCompleted: Flow<Boolean> get() = values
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
        override fun observeInspection(inspectionId: String): Flow<InspectionWithCaptures?> =
            error("Not used by startup")
        override suspend fun createInspection(): String = error("Not used by startup")
        override suspend fun saveCapture(capture: CaptureRecord): Boolean = error("Not used by startup")
        override suspend fun updateInspectionStatus(inspectionId: String, status: String): Boolean =
            error("Not used by startup")
        override suspend fun getInspection(inspectionId: String): InspectionWithCaptures? =
            error("Not used by startup")
    }
}
