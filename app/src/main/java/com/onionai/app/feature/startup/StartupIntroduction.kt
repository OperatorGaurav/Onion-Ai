package com.onionai.app.feature.startup

import android.graphics.Paint
import android.graphics.Typeface
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.withFrameNanos
import com.onionai.app.R
import com.onionai.app.core.localization.UiError
import com.onionai.app.ui.theme.OnionAITheme
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val IntroBackground = Color(0xFF0B0D10)
private val IntroText = Color(0xFFF2F4F5)
private val IntroMuted = Color(0xFF8B949B)
private val IntroGreen = Color(0xFF3DDC84)
private val ScanGreen = Color(0xFF7DFFB0)
private val WarningAmber = Color(0xFFFFB020)
private val RecordingRed = Color(0xFFFF5252)
private val ProgressTrack = Color(0xFF262D33)
private val BrandMagenta = Color(0xFFB13A7A)

/** Illustrative startup artwork, copied from the supplied HTML prototype. Not model output. */
private data class IllustrativeDetection(
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
    @StringRes val labelRes: Int,
    val color: Color
)

private data class CameraFeed(
    val imageResource: Int,
    val imageWidth: Int,
    val imageHeight: Int,
    val detections: List<IllustrativeDetection>
)

private val CameraFeeds = listOf(
    CameraFeed(
        R.drawable.intro_feed_1_single_red, 1080, 1920,
        listOf(IllustrativeDetection(.52f, .66f, .74f, .44f, R.string.intro_grade_a_healthy, IntroGreen))
    ),
    CameraFeed(
        R.drawable.intro_feed_2_two_red, 1200, 1500,
        listOf(
            IllustrativeDetection(.35f, .50f, .47f, .38f, R.string.intro_grade_b_peeling, WarningAmber),
            IllustrativeDetection(.78f, .44f, .42f, .36f, R.string.intro_grade_b_dark, WarningAmber)
        )
    ),
    CameraFeed(
        R.drawable.intro_feed_3_red_and_cut, 1280, 1920,
        listOf(
            IllustrativeDetection(.49f, .56f, .33f, .22f, R.string.intro_grade_a_healthy_95, IntroGreen),
            IllustrativeDetection(.79f, .567f, .27f, .15f, R.string.intro_inner_clean, IntroGreen)
        )
    )
)

/** A single full-screen animation driven by the reference's shared, monotonic timeline. */
@Composable
fun StartupIntroductionScreen(
    stage: IntroductionStage,
    completionError: UiError?,
    isCompleting: Boolean,
    onAdvance: (IntroductionStage) -> Unit,
    onSkip: () -> Unit = { onAdvance(stage) },
    onRetryCompletion: () -> Unit,
    autoAdvance: Boolean = true,
    initialElapsedMillis: Long = 0L
) {
    val completionErrorDescription = stringResource(R.string.intro_completion_error)
    val skipDescription = stringResource(R.string.intro_skip)
    val lifecycleOwner = LocalLifecycleOwner.current
    val elapsedMillis = rememberSaveable(stage) {
        mutableLongStateOf(initialElapsedMillis.coerceIn(0L, stage.durationMillis))
    }
    val frame = IntroductionTimeline.at(
        IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue)
    )

    LaunchedEffect(stage, lifecycleOwner, autoAdvance, isCompleting, completionError) {
        if (autoAdvance && !isCompleting && completionError == null) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                var previousFrame = 0L
                while (isActive && elapsedMillis.longValue < stage.durationMillis) {
                    val now = withFrameNanos { it }
                    if (previousFrame != 0L) {
                        val deltaMillis = ((now - previousFrame) / 1_000_000L).coerceAtLeast(0L)
                        elapsedMillis.longValue = min(
                            stage.durationMillis,
                            elapsedMillis.longValue + deltaMillis
                        )
                    }
                    previousFrame = now
                }
                if (elapsedMillis.longValue >= stage.durationMillis) onAdvance(stage)
            }
        }
    }

    Box(Modifier.fillMaxSize().background(IntroBackground)) {
        run {
            Box(Modifier.fillMaxSize().graphicsLayer {
                val time = IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue)
                alpha = if (time < IntroductionTimeline.FEED_START_MILLIS) 0f else {
                    ((time - IntroductionTimeline.FEED_START_MILLIS).toFloat() /
                        IntroductionTimeline.CROSSFADE_MILLIS).coerceIn(0f, 1f)
                }
            }) {
                AnimatedContent(
                    targetState = frame.feedIndex,
                    transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(350)) },
                    label = "intro-camera-feed"
                ) { feedIndex ->
                    val feed = CameraFeeds[feedIndex]
                    val image = ImageBitmap.imageResource(feed.imageResource)
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            val time = IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue)
                            val feedElapsed = (time - IntroductionTimeline.feedStartMillis(feedIndex)).coerceAtLeast(0L)
                            val zoom = 1f + 0.07f * (feedElapsed.toFloat() / IntroductionTimeline.FEED_MILLIS).coerceIn(0f, 1f)
                            scaleX = zoom
                            scaleY = zoom
                            transformOrigin = TransformOrigin(0.5f, 0.55f)
                        }
                    )
                }
            }

            Vignette(Modifier.fillMaxSize())

            DetectionOverlayLayer(
                feed = CameraFeeds[frame.feedIndex],
                stage = stage,
                elapsedMillis = elapsedMillis,
                modifier = Modifier.fillMaxSize()
            )

            Box(Modifier.fillMaxSize().graphicsLayer {
                alpha = IntroductionTimeline.at(
                    IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue)
                ).viewfinderAlpha
            }) {
                ViewfinderCorners(Modifier.fillMaxSize())
                Row(
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Canvas(Modifier.size(8.dp)) {
                        val phase = IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue) % 1_000L
                        val alpha = 0.6f + 0.4f * sin((phase / 1_000f * 2f * PI).toFloat()).let { (it + 1f) / 2f }
                        drawCircle(RecordingRed.copy(alpha = alpha))
                    }
                    Text(
                        text = stringResource(R.string.intro_scan_frame, java.text.NumberFormat.getIntegerInstance().format(frame.feedIndex + 1)),
                        modifier = Modifier.padding(start = 6.dp),
                        style = TextStyle(
                            color = IntroText,
                            fontSize = 12.sp,
                            letterSpacing = 1.68.sp,
                            shadow = androidx.compose.ui.graphics.Shadow(Color.Black, blurRadius = 4f)
                        )
                    )
                }
            }

            ScanLine(stage, elapsedMillis, Modifier.fillMaxSize())

            Box(Modifier.fillMaxSize().graphicsLayer {
                alpha = IntroductionTimeline.at(
                    IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue)
                ).flashAlpha
            }.background(Color.White))
        }

        if (frame.brandAlpha > 0f) {
            BrandReveal(elapsedMillis, stage)
        }

        if (completionError != null) {
            Text(
                text = stringResource(completionError.messageRes),
                modifier = Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding().padding(horizontal = 24.dp, vertical = 72.dp)
                    .semantics { contentDescription = completionErrorDescription },
                color = IntroText,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Row(
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
                .background(Color.Black.copy(alpha = 0.48f), RoundedCornerShape(24.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (completionError != null) {
                TextButton(
                    onClick = onRetryCompletion,
                    enabled = !isCompleting,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(if (isCompleting) R.string.scan_saving else R.string.action_retry), color = ScanGreen) }
            } else if (isCompleting) {
                Row(
                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = ScanGreen, strokeWidth = 2.dp)
                    Text(stringResource(R.string.intro_saving), color = IntroText, style = MaterialTheme.typography.labelMedium)
                }
            } else {
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.heightIn(min = 48.dp).semantics {
                        contentDescription = skipDescription
                    }
                ) {
                    Text(stringResource(R.string.intro_skip), color = ScanGreen)
                }
            }
        }
    }
}

@Composable
private fun Vignette(modifier: Modifier) {
    Canvas(modifier) {
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        val radius = hypot(size.width / 2f, size.height / 2f)
        drawRect(
            Brush.radialGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    0.55f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.45f)
                ),
                center = center,
                radius = radius
            )
        )
        drawRect(
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to Color.Black.copy(alpha = 0.45f),
                    0.18f to Color.Transparent,
                    0.78f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.5f)
                ),
                startY = 0f,
                endY = size.height
            )
        )
    }
}

@Composable
private fun ViewfinderCorners(modifier: Modifier) {
    Canvas(modifier) {
        val xInset = size.width * 0.07f
        val top = size.height * 0.12f
        val bottom = size.height * 0.86f
        val arm = 34.dp.toPx()
        val radius = 10.dp.toPx()
        val stroke = 3.dp.toPx()
        val color = Color.White.copy(alpha = 0.85f)
        val left = xInset
        val right = size.width - xInset

        fun corner(points: List<androidx.compose.ui.geometry.Offset>) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(points[0].x, points[0].y)
                quadraticTo(points[1].x, points[1].y, points[2].x, points[2].y)
                lineTo(points[3].x, points[3].y)
            }
            drawPath(path, color, style = Stroke(stroke))
        }

        corner(listOf(
            androidx.compose.ui.geometry.Offset(left + arm, top),
            androidx.compose.ui.geometry.Offset(left, top),
            androidx.compose.ui.geometry.Offset(left, top + radius),
            androidx.compose.ui.geometry.Offset(left, top + arm)
        ))
        corner(listOf(
            androidx.compose.ui.geometry.Offset(right - arm, top),
            androidx.compose.ui.geometry.Offset(right, top),
            androidx.compose.ui.geometry.Offset(right, top + radius),
            androidx.compose.ui.geometry.Offset(right, top + arm)
        ))
        corner(listOf(
            androidx.compose.ui.geometry.Offset(left, bottom - arm),
            androidx.compose.ui.geometry.Offset(left, bottom),
            androidx.compose.ui.geometry.Offset(left + radius, bottom),
            androidx.compose.ui.geometry.Offset(left + arm, bottom)
        ))
        corner(listOf(
            androidx.compose.ui.geometry.Offset(right, bottom - arm),
            androidx.compose.ui.geometry.Offset(right, bottom),
            androidx.compose.ui.geometry.Offset(right - radius, bottom),
            androidx.compose.ui.geometry.Offset(right - arm, bottom)
        ))
    }
}

@Composable
private fun ScanLine(stage: IntroductionStage, elapsedMillis: MutableLongState, modifier: Modifier) {
    val description = stringResource(R.string.intro_scan_line_description)
    Canvas(
        modifier.semantics { contentDescription = description }
    ) {
        val frame = IntroductionTimeline.at(
            IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue)
        )
        if (!frame.scanLineVisible) return@Canvas
        val y = size.height * frame.scanLineFraction
        val start = size.width * 0.06f
        val end = size.width * 0.94f
        val gradient = Brush.horizontalGradient(
            listOf(Color.Transparent, ScanGreen, Color.Transparent), startX = start, endX = end
        )
        drawLine(
            color = IntroGreen.copy(alpha = 0.12f),
            start = androidx.compose.ui.geometry.Offset(start, y),
            end = androidx.compose.ui.geometry.Offset(end, y),
            strokeWidth = 22.dp.toPx()
        )
        drawLine(
            color = IntroGreen.copy(alpha = 0.3f),
            start = androidx.compose.ui.geometry.Offset(start, y),
            end = androidx.compose.ui.geometry.Offset(end, y),
            strokeWidth = 8.dp.toPx()
        )
        drawLine(
            brush = gradient,
            start = androidx.compose.ui.geometry.Offset(start, y),
            end = androidx.compose.ui.geometry.Offset(end, y),
            strokeWidth = 3.dp.toPx()
        )
    }
}

@Composable
private fun DetectionOverlayLayer(
    feed: CameraFeed,
    stage: IntroductionStage,
    elapsedMillis: MutableLongState,
    modifier: Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val labelsDescription = remember(feed, context) {
        context.getString(R.string.intro_overlay_description) + " " +
            feed.detections.joinToString("; ") { context.getString(it.labelRes) }
    }
    Canvas(
        modifier.graphicsLayer {
            val time = IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue)
            val feedIndex = IntroductionTimeline.at(time).feedIndex
            val feedElapsed = (time - IntroductionTimeline.feedStartMillis(feedIndex)).coerceAtLeast(0L)
            val zoom = 1f + 0.07f * (feedElapsed.toFloat() / IntroductionTimeline.FEED_MILLIS).coerceIn(0f, 1f)
            scaleX = zoom
            scaleY = zoom
            transformOrigin = TransformOrigin(0.5f, 0.55f)
        }.semantics { contentDescription = labelsDescription }
    ) {
        val cropScale = max(size.width / feed.imageWidth, size.height / feed.imageHeight)
        val offsetX = (size.width - feed.imageWidth * cropScale) / 2f
        val offsetY = (size.height - feed.imageHeight * cropScale) / 2f
        val borderPx = 2.dp.toPx()
        val radiusPx = 10.dp.toPx()
        val padX = 7.dp.toPx()
        val padY = 3.dp.toPx()
        val gap = 5.dp.toPx()
        val minimumEdge = 8.dp.toPx()
        val textSizePx = 11.sp.toPx()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = textSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelHeight = textSizePx * 1.25f + padY * 2f
        val globalTime = IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue)
        val feedElapsed = IntroductionTimeline.at(globalTime).feedElapsedMillis
        val feedStart = IntroductionTimeline.feedStartMillis(IntroductionTimeline.at(globalTime).feedIndex)
        val zoom = 1f + 0.07f * ((globalTime - feedStart).coerceAtLeast(0L).toFloat() / IntroductionTimeline.FEED_MILLIS).coerceIn(0f, 1f)

        feed.detections.forEach { detection ->
            val centerX = offsetX + detection.centerX * feed.imageWidth * cropScale
            val centerY = offsetY + detection.centerY * feed.imageHeight * cropScale
            val width = detection.width * feed.imageWidth * cropScale
            val height = detection.height * feed.imageHeight * cropScale
            val centerYFraction = centerY / size.height
            val revealAt = IntroductionTimeline.boxRevealMillis(centerYFraction)
            val entrance = ((feedElapsed - revealAt).toFloat() / 300f).coerceIn(0f, 1f)
            if (entrance <= 0f) return@forEach

            val entranceScale = 1.25f - 0.25f * entrance
            val rectWidth = width * entranceScale
            val rectHeight = height * entranceScale
            val left = centerX - rectWidth / 2f
            val top = centerY - rectHeight / 2f
            drawRoundRect(
                color = detection.color.copy(alpha = entrance),
                topLeft = androidx.compose.ui.geometry.Offset(left, top),
                size = androidx.compose.ui.geometry.Size(rectWidth, rectHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusPx),
                style = Stroke(borderPx)
            )

            paint.alpha = (255 * entrance).toInt().coerceIn(0, 255)
            val label = context.getString(detection.labelRes)
            val labelWidth = paint.measureText(label) + padX * 2f
            val pivotX = size.width * 0.5f
            val pivotY = size.height * 0.55f
            val transformedLeft = pivotX + (left - borderPx - pivotX) * zoom
            val transformedTop = pivotY + (top - gap - labelHeight - pivotY) * zoom
            val screenLabelX = transformedLeft.coerceIn(
                minimumEdge,
                (size.width - labelWidth * zoom - minimumEdge).coerceAtLeast(minimumEdge)
            )
            val screenLabelY = transformedTop.coerceIn(
                minimumEdge,
                (size.height - labelHeight * zoom - minimumEdge).coerceAtLeast(minimumEdge)
            )
            val labelX = pivotX + (screenLabelX - pivotX) / zoom
            val labelY = pivotY + (screenLabelY - pivotY) / zoom
            drawRoundRect(
                color = detection.color.copy(alpha = entrance),
                topLeft = androidx.compose.ui.geometry.Offset(labelX, labelY),
                size = androidx.compose.ui.geometry.Size(labelWidth, labelHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
            )
            drawContext.canvas.nativeCanvas.drawText(
                label,
                labelX + padX,
                labelY + padY + textSizePx,
                paint
            )
        }
    }
}

@Composable
private fun BrandReveal(elapsedMillis: MutableLongState, stage: IntroductionStage) {
    val easing = remember { CubicBezierEasing(0.2f, 1.2f, 0.4f, 1f) }
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            alpha = IntroductionTimeline.at(
                IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue)
            ).brandAlpha
        }
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF3A1230), IntroBackground),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.4f),
                        radius = max(size.width, size.height) * 0.72f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.intro_onion_logo),
                contentDescription = stringResource(R.string.intro_logo_description),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(168.dp)
                    .aspectRatio(505f / 536f)
                    .drawBehind {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(Color(0x59BE3C78), Color.Transparent),
                                radius = 28.dp.toPx()
                            ),
                            radius = 28.dp.toPx(),
                            center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * 0.58f)
                        )
                    }
                    .graphicsLayer {
                        val frame = IntroductionTimeline.at(
                            IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue)
                        )
                        val scale = 0.7f + 0.3f * easing.transform(frame.logoScaleProgress)
                        scaleX = scale
                        scaleY = scale
                    }
            )
            Spacer(Modifier.height(20.dp))
            Text(
                "OnionAI",
                color = IntroText,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.64.sp
            )
            Text(stringResource(R.string.intro_tagline), color = IntroMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(26.dp))
            Box(
                Modifier.width(140.dp).height(4.dp)
                    .background(ProgressTrack, RoundedCornerShape(2.dp))
            ) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        val frame = IntroductionTimeline.at(
                            IntroductionTimeline.globalMillis(stage, elapsedMillis.longValue)
                        )
                        scaleX = frame.brandProgress
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }.background(Brush.horizontalGradient(listOf(BrandMagenta, IntroGreen)))
                )
            }
        }
    }
}

/** Preview-only fixed points in the existing startup animation. */
@Composable
private fun StartupIntroductionPreviewFrame(elapsedMillis: Long) {
    OnionAITheme(darkTheme = true, dynamicColor = false) {
        StartupIntroductionScreen(
            stage = IntroductionStage.INTRODUCTION,
            completionError = null,
            isCompleting = false,
            onAdvance = {},
            onSkip = {},
            onRetryCompletion = {},
            autoAdvance = false,
            initialElapsedMillis = elapsedMillis
        )
    }
}

@Preview(
    name = "Real onion scan",
    showBackground = true,
    device = "spec:width=393dp,height=852dp,dpi=440"
)
@Composable
private fun StartupRealOnionScanPreview() {
    StartupIntroductionPreviewFrame(elapsedMillis = 1_200L)
}

@Preview(
    name = "Second scan feed",
    showBackground = true,
    device = "spec:width=393dp,height=852dp,dpi=440"
)
@Composable
private fun StartupSecondFeedPreview() {
    StartupIntroductionPreviewFrame(elapsedMillis = 3_500L)
}

@Preview(
    name = "Third scan feed",
    showBackground = true,
    device = "spec:width=393dp,height=852dp,dpi=440"
)
@Composable
private fun StartupThirdFeedPreview() {
    StartupIntroductionPreviewFrame(elapsedMillis = 5_600L)
}

@Preview(
    name = "Brand reveal",
    showBackground = true,
    device = "spec:width=393dp,height=852dp,dpi=440"
)
@Composable
private fun StartupBrandRevealPreview() {
    StartupIntroductionPreviewFrame(elapsedMillis = 8_000L)
}
