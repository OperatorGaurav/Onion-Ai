package com.onionai.app.feature.startup

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.onionai.app.core.database.InspectionSummary
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class StartupContentTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun waitsForReadinessThenEntersAppWithoutShowingPrematureEmptyHistory() {
        val state = mutableStateOf<StartupState>(StartupState.WaitingForReadiness(introCompleted = true))
        var appBranchCreations = 0

        composeTestRule.setContent {
            StartupContent(state.value, onRetry = {}) {
                val branchInstance = remember { ++appBranchCreations }
                androidx.compose.material3.Text("Existing application $branchInstance")
            }
        }

        composeTestRule.onNodeWithContentDescription("Loading local inspection data").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Preparing OnionAI…").assertCountEquals(0)
        composeTestRule.onAllNodesWithContentDescription("OnionAI onion mark").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("No inspections yet", substring = true).assertCountEquals(0)

        composeTestRule.runOnIdle {
            state.value = StartupState.Ready(introCompleted = true, initialInspections = emptyList())
        }

        composeTestRule.onNodeWithText("Existing application 1").assertIsDisplayed()
        composeTestRule.onAllNodesWithContentDescription("Loading local inspection data").assertCountEquals(0)

        composeTestRule.runOnIdle {
            state.value = StartupState.Ready(
                introCompleted = true,
                initialInspections = listOf(InspectionSummary("inspection", 1L, "IN_PROGRESS", 0))
            )
        }

        composeTestRule.onNodeWithText("Existing application 1").assertIsDisplayed()
    }

    @Test
    fun firstLaunchShowsOneContinuousIntroBeforeHome() {
        val state = mutableStateOf<StartupState>(StartupState.IntroductionInProgress(IntroductionStage.INTRODUCTION))
        val unrelatedRecomposition = mutableStateOf(0)
        val lifecycleOwner = TestLifecycleOwner()
        composeTestRule.runOnUiThread {
            lifecycleOwner.registry.currentState = Lifecycle.State.STARTED
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                unrelatedRecomposition.value
                StartupContent(state.value, onRetry = {}, autoAdvanceIntroduction = false) {
                    androidx.compose.material3.Text("Existing application")
                }
            }
        }

        composeTestRule.onNodeWithText("Skip").assertIsDisplayed()
        composeTestRule.onNodeWithText("OnionAI").assertIsDisplayed()
        composeTestRule.onNodeWithText("Scan. Grade. Detect.").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Skip").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("Skip stage").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Skip intro").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("ONIONAI  /  INTRODUCTION").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Meet OnionAI").assertCountEquals(0)
        composeTestRule.onAllNodesWithContentDescription("Loading local inspection data").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Existing application").assertCountEquals(0)

        composeTestRule.runOnIdle { unrelatedRecomposition.value++ }
        composeTestRule.onNodeWithText("Skip").assertIsDisplayed()
        composeTestRule.runOnUiThread { lifecycleOwner.registry.currentState = Lifecycle.State.CREATED }
        composeTestRule.onNodeWithText("Skip").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Preparing OnionAI…").assertCountEquals(0)
        composeTestRule.runOnUiThread { lifecycleOwner.registry.currentState = Lifecycle.State.STARTED }
        composeTestRule.onNodeWithText("Skip").assertIsDisplayed()
        composeTestRule.runOnUiThread { lifecycleOwner.registry.currentState = Lifecycle.State.DESTROYED }
    }

    @Test
    fun cameraFeedUsesReferenceLabelAndIllustrativeOverlaysAreIdentified() {
        composeTestRule.setContent {
            StartupIntroductionScreen(
                stage = IntroductionStage.INTRODUCTION,
                completionError = null,
                isCompleting = false,
                onAdvance = {},
                onRetryCompletion = {},
                autoAdvance = false,
                initialElapsedMillis = 500L
            )
        }

        composeTestRule.onNodeWithText("SCANNING · 1/3").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(
            "Illustrative prototype overlays only, not real analysis results. Grade A · Healthy 97%"
        ).assertExists()
        composeTestRule.onAllNodesWithText("Designed for the field").assertCountEquals(0)
    }

    @Test
    fun brandRevealUsesTheReferenceNameAndTagline() {
        composeTestRule.setContent {
            StartupIntroductionScreen(
                stage = IntroductionStage.INTRODUCTION,
                completionError = null,
                isCompleting = false,
                onAdvance = {},
                onRetryCompletion = {},
                autoAdvance = false,
                initialElapsedMillis = 5_000L
            )
        }
        composeTestRule.onNodeWithText("OnionAI").assertIsDisplayed()
        composeTestRule.onNodeWithText("Scan. Grade. Detect.").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("OnionAI onion logo").assertIsDisplayed()
        composeTestRule.onNodeWithText("SCANNING · 3/3").assertExists()
        composeTestRule.onAllNodesWithContentDescription(
            "Illustrative prototype overlays only, not real analysis results. Grade A · Healthy 95%"
        ).assertCountEquals(0)
    }

    @Test
    fun skipImmediatelyBypassesRemainingIntroductionAndShowsReadiness() {
        val state = mutableStateOf<StartupState>(StartupState.IntroductionInProgress(IntroductionStage.INTRODUCTION))
        var completionSignals = 0
        composeTestRule.setContent {
            StartupContent(
                state = state.value,
                onRetry = {},
                onAdvanceIntroduction = {
                    completionSignals++
                    state.value = StartupState.WaitingForReadiness(introCompleted = true)
                },
                onSkipIntroduction = {
                    completionSignals++
                    state.value = StartupState.WaitingForReadiness(introCompleted = true)
                },
                autoAdvanceIntroduction = false,
                appContent = { androidx.compose.material3.Text("Existing application") }
            )
        }

        composeTestRule.onAllNodesWithText("Skip").assertCountEquals(1)
        composeTestRule.onNodeWithContentDescription("Skip introduction").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Skip stage").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Skip intro").assertCountEquals(0)
        composeTestRule.onNodeWithText("Skip").performClick()
        composeTestRule.onNodeWithContentDescription("Loading local inspection data").assertIsDisplayed()
        assertTrue(completionSignals == 1)
    }

    @Test
    fun singleIntroCompletesAfterSixSecondTimeline() {
        val state = mutableStateOf<StartupState>(StartupState.IntroductionInProgress(IntroductionStage.INTRODUCTION))
        var completionSignals = 0
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            StartupContent(
                state = state.value,
                onRetry = {},
                onAdvanceIntroduction = {
                    completionSignals++
                    state.value = StartupState.WaitingForReadiness(introCompleted = true)
                },
                onSkipIntroduction = {
                    completionSignals++
                    state.value = StartupState.WaitingForReadiness(introCompleted = true)
                },
                appContent = { androidx.compose.material3.Text("Existing application") }
            )
        }

        composeTestRule.mainClock.advanceTimeBy(6_200L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Loading local inspection data").assertIsDisplayed()
        assertTrue(completionSignals == 1)
    }

    @Test
    fun timelinePausesWhileStoppedAndResumesAtItsExistingStage() {
        lateinit var lifecycleOwner: TestLifecycleOwner
        composeTestRule.runOnUiThread {
            lifecycleOwner = TestLifecycleOwner().apply {
                registry.currentState = Lifecycle.State.STARTED
            }
        }
        var completedStages = 0
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
                StartupIntroductionScreen(
                    stage = IntroductionStage.INTRODUCTION,
                    completionError = null,
                    isCompleting = false,
                    onAdvance = { completedStages++ },
                    onRetryCompletion = {},
                    initialElapsedMillis = 0L
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(600L)
        composeTestRule.runOnUiThread { lifecycleOwner.registry.currentState = Lifecycle.State.CREATED }
        composeTestRule.mainClock.advanceTimeBy(2_000L)
        composeTestRule.runOnIdle { assertTrue(completedStages == 0) }

        composeTestRule.runOnUiThread { lifecycleOwner.registry.currentState = Lifecycle.State.STARTED }
        composeTestRule.mainClock.advanceTimeBy(1_200L)
        composeTestRule.runOnIdle { assertTrue(completedStages == 0) }
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()
        assertTrue(completedStages == 1)
        composeTestRule.runOnUiThread {
            lifecycleOwner.registry.currentState = Lifecycle.State.DESTROYED
        }
    }

    @Test
    fun introPreferenceFailureShowsAccessibleRetry() {
        var retryCalled = false
        composeTestRule.setContent {
            StartupContent(
                state = StartupState.IntroductionCompletionError(
                    stage = IntroductionStage.INTRODUCTION,
                    cause = IOException("simulated preference failure")
                ),
                onRetry = {},
                onRetryIntroCompletion = { retryCalled = true },
                autoAdvanceIntroduction = false,
                appContent = { androidx.compose.material3.Text("Existing application") }
            )
        }

        composeTestRule.onNodeWithText("The introduction could not be saved. Check device storage and retry.")
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Retry").assertIsDisplayed().performClick()
        assertTrue(retryCalled)
    }

    @Test
    fun retryErrorActionInvokesRetryCallback() {
        var retryCalled = false
        composeTestRule.setContent {
            StartupContent(
                state = StartupState.Error("Local startup data could not be loaded.", IOException("simulated")),
                onRetry = { retryCalled = true },
                appContent = { androidx.compose.material3.Text("Existing application") }
            )
        }

        composeTestRule.onNodeWithText("Unable to prepare OnionAI").assertIsDisplayed()
        composeTestRule.onNodeWithText("Retry").assertIsDisplayed().performClick()
        assertTrue(retryCalled)
    }
}

private class TestLifecycleOwner : LifecycleOwner {
    val registry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = registry
}

