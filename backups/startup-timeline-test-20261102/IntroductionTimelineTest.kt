package com.onionai.app.feature.startup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntroductionTimelineTest {
    @Test
    fun feedsAndBrandRunInOrderAcrossTheSixSecondTimeline() {
        assertFalse(IntroductionTimeline.at(299L).scanLineVisible)
        assertEquals(0, IntroductionTimeline.at(300L).feedIndex)
        assertEquals(0, IntroductionTimeline.at(1_799L).feedIndex)
        assertEquals(1, IntroductionTimeline.at(1_800L).feedIndex)
        assertEquals(2, IntroductionTimeline.at(3_200L).feedIndex)
        assertFalse(IntroductionTimeline.at(4_600L).scanLineVisible)
        assertEquals(0, IntroductionTimeline.at(1_800L).feedElapsedMillis)
        assertEquals(0, IntroductionTimeline.at(3_200L).feedElapsedMillis)
        assertEquals(6_000L, IntroductionTimeline.TOTAL_MILLIS)
        assertEquals(IntroductionStage.BRAND, IntroductionStage.FEED_THREE.next())
        assertEquals(null, IntroductionStage.BRAND.next())
    }

    @Test
    fun viewfinderAndFeedCrossfadeUseTheirReferenceDurations() {
        assertEquals(0f, IntroductionTimeline.at(200L).viewfinderAlpha, 0.001f)
        assertEquals(1f, IntroductionTimeline.at(800L).viewfinderAlpha, 0.001f)
        assertEquals(0f, IntroductionTimeline.at(1_800L).crossfadeProgress, 0.001f)
        assertEquals(1f, IntroductionTimeline.at(2_150L).crossfadeProgress, 0.001f)
    }

    @Test
    fun scanLineMovesThroughSeventyEightPercentThenHoldsAndResetsForNextFeed() {
        assertEquals(0.12f, IntroductionTimeline.at(300L).scanLineFraction, 0.001f)
        assertEquals(0.88f, IntroductionTimeline.at(300L + IntroductionTimeline.SCAN_TRAVEL_MILLIS).scanLineFraction, 0.001f)
        assertEquals(0.88f, IntroductionTimeline.at(1_799L).scanLineFraction, 0.001f)
        assertEquals(0.12f, IntroductionTimeline.at(1_800L).scanLineFraction, 0.001f)
    }

    @Test
    fun detectionRevealIsTiedToTheFeedScanLineThreshold() {
        val centerY = 0.66f
        val revealAt = IntroductionTimeline.boxRevealMillis(centerY)
        val before = IntroductionTimeline.at(300L + revealAt - 1L)
        val at = IntroductionTimeline.at(300L + revealAt)

        assertTrue(before.scanLineFraction < centerY - 0.05f)
        assertEquals(centerY - 0.05f, at.scanLineFraction, 0.002f)
    }

    @Test
    fun brandOverlayLogoAndProgressFollowTheReferenceTiming() {
        assertEquals(0f, IntroductionTimeline.at(4_599L).brandAlpha, 0.001f)
        assertEquals(0f, IntroductionTimeline.at(4_600L).brandAlpha, 0.001f)
        assertEquals(1f, IntroductionTimeline.at(5_250L).brandAlpha, 0.001f)
        assertEquals(0f, IntroductionTimeline.at(4_799L).brandProgress, 0.001f)
        assertEquals(0f, IntroductionTimeline.at(4_800L).brandProgress, 0.001f)
        assertEquals(0.5f, IntroductionTimeline.at(5_400L).brandProgress, 0.001f)
        assertEquals(1f, IntroductionTimeline.at(6_000L).brandProgress, 0.001f)
        assertEquals(0f, IntroductionTimeline.at(4_600L).logoScaleProgress, 0.001f)
        assertEquals(0.5f, IntroductionTimeline.at(5_000L).logoScaleProgress, 0.01f)
    }

    @Test
    fun stageLocalClocksMapToOneMonotonicReferenceClock() {
        assertEquals(1_800L, IntroductionTimeline.globalMillis(IntroductionStage.FEED_TWO, 0L))
        assertEquals(3_200L, IntroductionTimeline.globalMillis(IntroductionStage.FEED_THREE, 0L))
        assertEquals(4_600L, IntroductionTimeline.globalMillis(IntroductionStage.BRAND, 0L))
        assertEquals(6_000L, IntroductionTimeline.globalMillis(IntroductionStage.BRAND, 1_400L))
    }
}
