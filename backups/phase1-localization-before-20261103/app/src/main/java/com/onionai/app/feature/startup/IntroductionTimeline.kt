package com.onionai.app.feature.startup

import kotlin.math.max

/** Pure reference-clock math matching reference_preview.html and SPEC.md. */
internal object IntroductionTimeline {
    const val VIEWFINDER_START_MILLIS = 200L
    const val VIEWFINDER_FADE_MILLIS = 600L
    const val FEED_START_MILLIS = 500L
    const val FEED_MILLIS = 2_100L
    const val FIRST_FEED_START_MILLIS = FEED_START_MILLIS
    const val SECOND_FEED_START_MILLIS = FIRST_FEED_START_MILLIS + FEED_MILLIS // 2,600L
    const val THIRD_FEED_START_MILLIS = SECOND_FEED_START_MILLIS + FEED_MILLIS // 4,700L
    const val FEEDS_END_MILLIS = THIRD_FEED_START_MILLIS + FEED_MILLIS // 6,800L
    const val SCAN_TRAVEL_MILLIS = (FEED_MILLIS * 0.78f).toLong() // 1,638L
    const val CROSSFADE_MILLIS = 350L
    const val FLASH_MILLIS = 350L
    const val BRAND_START_MILLIS = 7_000L
    const val BRAND_FADE_MILLIS = 900L
    const val LOGO_SCALE_MILLIS = 1_100L
    const val BRAND_PROGRESS_START_MILLIS = 7_400L
    const val BRAND_PROGRESS_MILLIS = 1_600L
    const val TOTAL_MILLIS = 9_000L

    data class Frame(
        val feedIndex: Int,
        val feedElapsedMillis: Long,
        val viewfinderAlpha: Float,
        val crossfadeProgress: Float,
        val scanLineVisible: Boolean,
        val scanLineFraction: Float,
        val flashAlpha: Float,
        val brandAlpha: Float,
        val logoScaleProgress: Float,
        val brandProgress: Float
    )

    fun globalMillis(stage: IntroductionStage, stageElapsedMillis: Long): Long {
        return stageElapsedMillis.coerceIn(0L, TOTAL_MILLIS)
    }

    fun feedStartMillis(feedIndex: Int): Long = when (feedIndex) {
        0 -> FIRST_FEED_START_MILLIS
        1 -> SECOND_FEED_START_MILLIS
        else -> THIRD_FEED_START_MILLIS
    }

    fun at(globalMillis: Long): Frame {
        val time = globalMillis.coerceIn(0L, TOTAL_MILLIS)
        val feedIndex = when {
            time < SECOND_FEED_START_MILLIS -> 0
            time < THIRD_FEED_START_MILLIS -> 1
            else -> 2
        }
        val feedStart = feedStartMillis(feedIndex)
        val feedElapsed = max(0L, time - feedStart)
        val inFeedTimeline = time >= FIRST_FEED_START_MILLIS && time < FEEDS_END_MILLIS
        val brandElapsed = max(0L, time - BRAND_START_MILLIS)

        return Frame(
            feedIndex = feedIndex,
            feedElapsedMillis = feedElapsed,
            viewfinderAlpha = fraction(time - VIEWFINDER_START_MILLIS, VIEWFINDER_FADE_MILLIS),
            crossfadeProgress = if (inFeedTimeline) fraction(feedElapsed, CROSSFADE_MILLIS) else 1f,
            scanLineVisible = inFeedTimeline,
            scanLineFraction = if (inFeedTimeline) {
                0.12f + 0.76f * fraction(feedElapsed, SCAN_TRAVEL_MILLIS)
            } else {
                0.88f
            },
            flashAlpha = if (inFeedTimeline) 0.5f * (1f - fraction(feedElapsed, FLASH_MILLIS)) else 0f,
            brandAlpha = fraction(brandElapsed, BRAND_FADE_MILLIS),
            logoScaleProgress = fraction(brandElapsed, LOGO_SCALE_MILLIS),
            brandProgress = fraction(time - BRAND_PROGRESS_START_MILLIS, BRAND_PROGRESS_MILLIS)
        )
    }

    /** The scan line reveals a box when it reaches its center, five percent early. */
    fun boxRevealMillis(centerYFraction: Float): Long {
        val requiredScanFraction = ((centerYFraction - 0.05f - 0.12f) / 0.76f).coerceIn(0f, 1f)
        return (requiredScanFraction * SCAN_TRAVEL_MILLIS).toLong()
    }

    private fun fraction(value: Long, duration: Long): Float =
        if (duration <= 0L) 1f else (value.toFloat() / duration).coerceIn(0f, 1f)
}
