package com.onionai.app.feature.startup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntroductionTimelineTest {
    @Test
    fun introductionIsOneContinuousNineSecondStage() {
        assertEquals(listOf(IntroductionStage.INTRODUCTION), IntroductionStage.values().toList())
        assertEquals(9_000L, IntroductionStage.INTRODUCTION.durationMillis)
        assertEquals(IntroductionStage.INTRODUCTION.durationMillis, IntroductionTimeline.TOTAL_MILLIS)
        assertEquals(0L, IntroductionTimeline.globalMillis(IntroductionStage.INTRODUCTION, -1L))
        assertEquals(9_000L, IntroductionTimeline.globalMillis(IntroductionStage.INTRODUCTION, 9_001L))
    }

    @Test
    fun threeFeedTransitionsUseTheirActualTimelineBoundaries() {
        assertEquals(500L, IntroductionTimeline.FEED_START_MILLIS)
        assertEquals(2_600L, IntroductionTimeline.SECOND_FEED_START_MILLIS)
        assertEquals(4_700L, IntroductionTimeline.THIRD_FEED_START_MILLIS)
        assertEquals(6_800L, IntroductionTimeline.FEEDS_END_MILLIS)

        assertFalse(IntroductionTimeline.at(499L).scanLineVisible)
        assertEquals(0, IntroductionTimeline.at(500L).feedIndex)
        assertEquals(0L, IntroductionTimeline.at(500L).feedElapsedMillis)
        assertEquals(0, IntroductionTimeline.at(2_599L).feedIndex)
        assertEquals(1, IntroductionTimeline.at(2_600L).feedIndex)
        assertEquals(0L, IntroductionTimeline.at(2_600L).feedElapsedMillis)
        assertEquals(1, IntroductionTimeline.at(4_699L).feedIndex)
        assertEquals(2, IntroductionTimeline.at(4_700L).feedIndex)
        assertEquals(0L, IntroductionTimeline.at(4_700L).feedElapsedMillis)
        assertTrue(IntroductionTimeline.at(6_799L).scanLineVisible)
        assertFalse(IntroductionTimeline.at(6_800L).scanLineVisible)
    }

    @Test
    fun viewfinderFadeAndFeedCrossfadeHonorStartAndEndBoundaries() {
        assertEquals(0f, IntroductionTimeline.at(199L).viewfinderAlpha, 0.001f)
        assertEquals(0f, IntroductionTimeline.at(200L).viewfinderAlpha, 0.001f)
        assertEquals(0.5f, IntroductionTimeline.at(500L).viewfinderAlpha, 0.001f)
        assertEquals(1f, IntroductionTimeline.at(800L).viewfinderAlpha, 0.001f)

        assertEquals(0f, IntroductionTimeline.at(500L).crossfadeProgress, 0.001f)
        assertEquals(1f, IntroductionTimeline.at(850L).crossfadeProgress, 0.001f)
        assertEquals(0f, IntroductionTimeline.at(2_600L).crossfadeProgress, 0.001f)
        assertEquals(1f, IntroductionTimeline.at(2_950L).crossfadeProgress, 0.001f)
    }

    @Test
    fun scanLineTravelsHoldsResetsAndControlsDetectionReveal() {
        val firstFeedStart = IntroductionTimeline.FEED_START_MILLIS
        val travelEnd = firstFeedStart + IntroductionTimeline.SCAN_TRAVEL_MILLIS
        assertEquals(0.12f, IntroductionTimeline.at(firstFeedStart).scanLineFraction, 0.001f)
        assertEquals(0.88f, IntroductionTimeline.at(travelEnd).scanLineFraction, 0.001f)
        assertEquals(0.88f, IntroductionTimeline.at(2_599L).scanLineFraction, 0.001f)
        assertEquals(0.12f, IntroductionTimeline.at(2_600L).scanLineFraction, 0.001f)

        val centerY = 0.66f
        val revealAt = IntroductionTimeline.boxRevealMillis(centerY)
        val before = IntroductionTimeline.at(firstFeedStart + revealAt - 1L)
        val at = IntroductionTimeline.at(firstFeedStart + revealAt)
        assertTrue(before.scanLineFraction < centerY - 0.05f)
        assertEquals(centerY - 0.05f, at.scanLineFraction, 0.002f)
    }

    @Test
    fun brandRevealAndProgressFinishAtTheNineSecondCompletionBoundary() {
        assertEquals(0f, IntroductionTimeline.at(6_999L).brandAlpha, 0.001f)
        assertEquals(0f, IntroductionTimeline.at(7_000L).brandAlpha, 0.001f)
        assertEquals(0.5f, IntroductionTimeline.at(7_450L).brandAlpha, 0.001f)
        assertEquals(1f, IntroductionTimeline.at(7_900L).brandAlpha, 0.001f)

        assertEquals(0f, IntroductionTimeline.at(7_399L).brandProgress, 0.001f)
        assertEquals(0f, IntroductionTimeline.at(7_400L).brandProgress, 0.001f)
        assertEquals(0.5f, IntroductionTimeline.at(8_200L).brandProgress, 0.001f)
        assertEquals(1f, IntroductionTimeline.at(9_000L).brandProgress, 0.001f)
        assertEquals(0.5f, IntroductionTimeline.at(7_550L).logoScaleProgress, 0.01f)
        assertEquals(1f, IntroductionTimeline.at(9_000L).logoScaleProgress, 0.001f)
    }

    @Test
    fun timelineClampsBeforeStartAndAfterCompletion() {
        assertEquals(IntroductionTimeline.at(0L), IntroductionTimeline.at(-500L))
        assertEquals(IntroductionTimeline.at(9_000L), IntroductionTimeline.at(12_000L))
        assertEquals(1f, IntroductionTimeline.at(Long.MAX_VALUE).brandProgress, 0.001f)
    }
}
