@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.onionai.app.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onionai.app.R
import com.onionai.app.BuildConfig
import com.onionai.app.core.database.InspectionSummary
import com.onionai.app.core.localization.UiError
import com.onionai.app.ui.theme.OnionAITheme
import com.onionai.app.ui.theme.LocalAppAnimationsEnabled
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable private fun homeIvory() = MaterialTheme.colorScheme.background
@Composable private fun homeForest() = MaterialTheme.colorScheme.primary
private val DeepForest = Color(0xFF034325)
private val BrightGreen = Color(0xFF12A64A)
@Composable private fun homePaleGreen() = MaterialTheme.colorScheme.surfaceVariant
@Composable private fun homeInk() = MaterialTheme.colorScheme.onSurface
@Composable private fun homeMuted() = MaterialTheme.colorScheme.onSurfaceVariant

@Composable
fun HomeScreen(
    onNewInspectionClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onReplayIntroduction: () -> Unit = {},
    modifier: Modifier = Modifier,
    recentInspections: List<InspectionSummary> = emptyList(),
    isStartingInspection: Boolean = false,
    startErrorMessage: UiError? = null,
    onResumeInspectionClick: (String) -> Unit = {},
    onReportsClick: () -> Unit = onHistoryClick,
    onGuideClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    val animationsEnabled = LocalAppAnimationsEnabled.current
    var showInspectionChoices by remember { mutableStateOf(false) }
    var headerMessage by remember { mutableIntStateOf(0) }
    val appLocale = LocalConfiguration.current.locales[0]
    val unfinished = recentInspections.firstOrNull { it.status == "IN_PROGRESS" }
    val today = LocalDate.now()
    val startedToday = recentInspections.filter { summary ->
        Instant.ofEpochMilli(summary.createdAtMillis).atZone(ZoneId.systemDefault()).toLocalDate() == today
    }
    val completedToday = startedToday.count { it.status == "COMPLETED" }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = homeIvory(),
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            HomeBottomNavigation(
                selected = "home", onHome = {}, onReports = onReportsClick,
                onGuide = onGuideClick, onSettings = onSettingsClick
            )
        }
    ) { scaffoldInsets ->
        Box(Modifier.fillMaxSize().padding(scaffoldInsets).background(homeIvory())) {
            Image(
                painter = painterResource(R.drawable.home_agricultural_landscape),
                contentDescription = stringResource(R.string.home_fields_description),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(178.dp),
                contentScale = ContentScale.FillBounds
            )

            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp).padding(top = 9.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(visible = true, enter = if (animationsEnabled) fadeIn(tween(280)) + slideInVertically(tween(280)) { it / 14 } else EnterTransition.None) {
                    Column(verticalArrangement = Arrangement.spacedBy(27.dp)) {
                        BrandingHeader(
                            onNotifications = onNotificationsClick,
                            onProfile = onProfileClick
                        )
                        GreetingArtwork(animationsEnabled)
                    }
                }

                AnimatedVisibility(visible = true, enter = if (animationsEnabled) fadeIn(tween(360)) + slideInVertically(tween(360)) { it / 16 } else EnterTransition.None) {
                    DashboardCard(completedToday = completedToday)
                }

                AnimatedVisibility(visible = true, enter = if (animationsEnabled) fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 18 } else EnterTransition.None) {
                    InspectionActionCard(animationsEnabled, onClick = { showInspectionChoices = true })
                }

                if (BuildConfig.DEBUG) {
                    FilledTonalButton(
                        onClick = onReplayIntroduction,
                        modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = homePaleGreen(), contentColor = homeForest()),
                        elevation = ButtonDefaults.filledTonalButtonElevation(defaultElevation = 1.dp, pressedElevation = 2.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(stringResource(R.string.home_replay_intro), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showInspectionChoices) {
        ModalBottomSheet(onDismissRequest = { showInspectionChoices = false }, containerColor = homeIvory()) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.home_inspection), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = homeInk())
                if (unfinished != null) {
                    Text(stringResource(R.string.home_unfinished_saved), color = homeMuted())
                    Button(
                        onClick = { showInspectionChoices = false; onResumeInspectionClick(unfinished.id) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.home_resume_inspection))
                    }
                } else {
                    Text(stringResource(R.string.home_no_unfinished), color = homeMuted())
                }
                OutlinedButton(
                    onClick = { showInspectionChoices = false; onNewInspectionClick() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp),
                    enabled = !isStartingInspection
                ) {
                    if (isStartingInspection) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.home_start_inspection)) }
                }
            }
        }
    }

    if (headerMessage != 0 || startErrorMessage != null) {
        AlertDialog(
            onDismissRequest = { headerMessage = 0 },
            confirmButton = { TextButton(onClick = { headerMessage = 0 }) { Text(stringResource(R.string.action_ok)) } },
            text = {
                Text(stringResource(startErrorMessage?.messageRes ?: headerMessage))
            }
        )
    }
}

@Composable
private fun BrandingHeader(onNotifications: () -> Unit, onProfile: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Image(
            painter = painterResource(R.drawable.home_brand_mark), contentDescription = stringResource(R.string.accessibility_logo),
            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop
        )
        Box(Modifier.width(1.dp).height(40.dp).background(homeForest().copy(alpha = .75f)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text("OnionAI", fontSize = 25.sp, lineHeight = 28.sp, color = homeForest(), fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.home_brand_subtitle), fontSize = 10.5.sp, lineHeight = 13.sp, color = homeMuted(), maxLines = 1)
        }
        HeaderButton(stringResource(R.string.accessibility_notifications), onNotifications) { BellGlyph(Modifier.size(24.dp), homeInk()) }
        HeaderButton(stringResource(R.string.accessibility_profile), onProfile) { PersonGlyph(Modifier.size(24.dp), homeForest()) }
    }
}

@Composable
private fun HeaderButton(label: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.size(43.dp).shadow(3.dp, CircleShape).clickable(onClick = onClick)
            .semantics { contentDescription = label },
        shape = CircleShape, color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp
    ) { Box(contentAlignment = Alignment.Center) { icon() } }
}

@Composable
private fun GreetingArtwork(animationsEnabled: Boolean) {
    val transition = rememberInfiniteTransition(label = "homeWaves")
    val wavePhase = if (animationsEnabled) transition.animateFloat(
        initialValue = -.025f, targetValue = .025f,
        animationSpec = infiniteRepeatable(tween(9_000), RepeatMode.Reverse), label = "wavePhase"
    ).value else 0f
    Box(Modifier.fillMaxWidth().height(120.dp)) {
        RollingWaves(Modifier.fillMaxWidth().height(56.dp).align(Alignment.BottomCenter), wavePhase)
        Column(Modifier.align(Alignment.TopStart).padding(top = 5.dp).fillMaxWidth(.60f)) {
            Text(stringResource(R.string.home_greeting), fontSize = 23.sp, lineHeight = 28.sp, color = homeInk(), fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.height(5.dp))
            Text(stringResource(R.string.home_greeting_subtitle), fontSize = 11.sp, lineHeight = 15.sp, color = homeMuted(), maxLines = 1)
        }
        Image(
            painter = painterResource(R.drawable.home_onion_pair), contentDescription = stringResource(R.string.home_onion_pair),
            modifier = Modifier.align(Alignment.BottomEnd).width(170.dp).height(132.dp), contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun RollingWaves(modifier: Modifier = Modifier, phase: Float = 0f) {
    Canvas(modifier) {
        val first = Path().apply {
            moveTo(0f, size.height * .42f)
            cubicTo(size.width * .17f, size.height * (.08f + phase), size.width * .27f, size.height * (.68f - phase), size.width * .47f, size.height * .48f)
            cubicTo(size.width * .69f, size.height * (.2f - phase), size.width * .8f, size.height * (.68f + phase), size.width, size.height * .25f)
            lineTo(size.width, size.height); lineTo(0f, size.height); close()
        }
        drawPath(first, Color(0xFFE6F3D3).copy(alpha = .88f))
        val second = Path().apply {
            moveTo(0f, size.height * .68f)
            cubicTo(size.width * .22f, size.height * .33f, size.width * .32f, size.height * .9f, size.width * .55f, size.height * .66f)
            cubicTo(size.width * .75f, size.height * .43f, size.width * .87f, size.height * .88f, size.width, size.height * .55f)
            lineTo(size.width, size.height); lineTo(0f, size.height); close()
        }
        drawPath(second, Color(0xFFD9EDC1).copy(alpha = .7f))
    }
}

@Composable
private fun DashboardCard(completedToday: Int) {
    val appLocale = LocalConfiguration.current.locales[0]
    Surface(
        modifier = Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(23.dp)),
        shape = RoundedCornerShape(23.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                ChartGlyph(Modifier.size(24.dp), BrightGreen)
                Text(stringResource(R.string.home_dashboard), fontSize = 18.sp, color = homeForest(), fontWeight = FontWeight.Bold, maxLines = 1)
                Box(Modifier.weight(1f).height(1.dp).background(homeForest().copy(alpha = .72f)))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MetricBlock(
                    title = stringResource(R.string.home_inspections), value = java.text.NumberFormat.getIntegerInstance(appLocale).format(completedToday), caption = stringResource(R.string.home_completed_today),
                    icon = { ClipboardGlyph(Modifier.size(28.dp), homeForest()) }, modifier = Modifier.weight(1f)
                )
                Box(Modifier.width(1.dp).height(48.dp).background(Color(0xFF9BA6A9)))
                MetricBlock(
                    title = stringResource(R.string.home_total_weight), value = stringResource(R.string.home_weight_missing), caption = stringResource(R.string.home_not_recorded),
                    icon = { WeightGlyph(Modifier.size(29.dp), homeForest()) }, modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricBlock(title: String, value: String, caption: String, icon: @Composable () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Surface(Modifier.size(43.dp), color = homePaleGreen(), shape = RoundedCornerShape(14.dp)) { Box(contentAlignment = Alignment.Center) { icon() } }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, fontSize = 12.sp, color = homeInk(), fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(value, fontSize = 21.sp, lineHeight = 24.sp, color = homeInk(), fontWeight = FontWeight.Bold, maxLines = 1)
            Text(caption, fontSize = 8.5.sp, lineHeight = 10.sp, color = homeMuted(), maxLines = 1)
        }
    }
}

@Composable
private fun InspectionActionCard(animationsEnabled: Boolean, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "inspectionCardLight")
    val lightPosition = if (animationsEnabled) transition.animateFloat(
        initialValue = -.3f, targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(9_000, easing = LinearEasing), RepeatMode.Restart), label = "lightPosition"
    ).value else -.3f
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 114.dp).shadow(8.dp, RoundedCornerShape(25.dp)),
        shape = RoundedCornerShape(25.dp),
        colors = CardDefaults.cardColors(containerColor = DeepForest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 114.dp).background(Brush.linearGradient(listOf(Color(0xFF12A44B), Color(0xFF00652F), DeepForest)))) {
            InspectionPatterns(Modifier.fillMaxSize(), lightPosition)
            Row(Modifier.fillMaxWidth().padding(horizontal = 17.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                CameraGlyph(Modifier.size(58.dp), Color.White)
                Spacer(Modifier.width(13.dp))
                Box(Modifier.width(1.dp).height(63.dp).background(Color.White.copy(alpha = .74f)))
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(stringResource(R.string.home_inspection), fontSize = 22.sp, lineHeight = 27.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.home_action_subtitle), fontSize = 12.5.sp, lineHeight = 17.sp, color = Color.White, maxLines = 2)
                }
                Spacer(Modifier.width(8.dp))
                Surface(Modifier.size(40.dp), shape = CircleShape, color = Color.White.copy(alpha = .25f)) {
                    Box(contentAlignment = Alignment.Center) { ArrowGlyph(Modifier.size(23.dp), Color.White) }
                }
            }
        }
    }
}

@Composable
private fun InspectionPatterns(modifier: Modifier = Modifier, lightPosition: Float = 0f) {
    Canvas(modifier) {
        repeat(8) { index ->
            val path = Path().apply {
                moveTo(size.width * (.52f + index * .035f), 0f)
                cubicTo(size.width * (.68f + index * .02f), size.height * .12f, size.width * (.64f + index * .02f), size.height * .62f, size.width, size.height * (.16f + index * .025f))
            }
            drawPath(path, Color.White.copy(alpha = .11f), style = Stroke(1.dp.toPx()))
        }
        val hill = Path().apply {
            moveTo(0f, size.height * .92f)
            cubicTo(size.width * .26f, size.height * .72f, size.width * .46f, size.height * 1.05f, size.width * .7f, size.height * .9f)
            cubicTo(size.width * .82f, size.height * .82f, size.width * .91f, size.height * .85f, size.width, size.height * .76f)
            lineTo(size.width, size.height); lineTo(0f, size.height); close()
        }
        drawPath(hill, Color(0xFF24C55B).copy(alpha = .35f))
        val sweepX = size.width * lightPosition
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = .075f), Color.Transparent),
                start = androidx.compose.ui.geometry.Offset(sweepX - 85.dp.toPx(), 0f),
                end = androidx.compose.ui.geometry.Offset(sweepX + 85.dp.toPx(), size.height)
            ),
            size = size
        )
    }
}

@Composable
private fun HomeGlyph(kind: String, modifier: Modifier = Modifier, tint: Color) {
    val descriptionRes = when (kind) {
        "home" -> R.string.nav_home_accessibility
        "reports" -> R.string.nav_reports_accessibility
        "guide" -> R.string.nav_guide_accessibility
        "profile" -> R.string.accessibility_profile
        else -> R.string.nav_settings_accessibility
    }
    val description = stringResource(descriptionRes)
    Canvas(modifier.semantics { contentDescription = description }) {
        val sw = 2.dp.toPx()
        when (kind) {
            "home" -> {
                val roof = Path().apply { moveTo(size.width * .12f, size.height * .46f); lineTo(size.width * .5f, size.height * .14f); lineTo(size.width * .88f, size.height * .46f) }
                drawPath(roof, tint, style = Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                drawRoundRect(tint, androidx.compose.ui.geometry.Offset(size.width * .23f, size.height * .43f), androidx.compose.ui.geometry.Size(size.width * .54f, size.height * .46f), androidx.compose.ui.geometry.CornerRadius(sw), style = Stroke(sw))
                drawRect(tint, androidx.compose.ui.geometry.Offset(size.width * .45f, size.height * .63f), androidx.compose.ui.geometry.Size(size.width * .13f, size.height * .26f), style = Stroke(sw))
            }
            "reports" -> {
                drawRoundRect(tint, androidx.compose.ui.geometry.Offset(size.width * .2f, size.height * .12f), androidx.compose.ui.geometry.Size(size.width * .6f, size.height * .76f), androidx.compose.ui.geometry.CornerRadius(sw), style = Stroke(sw))
                repeat(3) { i ->
                    val y = size.height * (.36f + i * .18f)
                    drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * .34f, y), androidx.compose.ui.geometry.Offset(size.width * .67f, y), sw)
                }
            }
            "guide" -> {
                val left = Path().apply { moveTo(size.width * .5f, size.height * .82f); cubicTo(size.width * .38f, size.height * .7f, size.width * .13f, size.height * .88f, size.width * .13f, size.height * .72f); lineTo(size.width * .13f, size.height * .18f); cubicTo(size.width * .3f, size.height * .08f, size.width * .42f, size.height * .17f, size.width * .5f, size.height * .27f) }
                val right = Path().apply { moveTo(size.width * .5f, size.height * .82f); cubicTo(size.width * .62f, size.height * .7f, size.width * .87f, size.height * .88f, size.width * .87f, size.height * .72f); lineTo(size.width * .87f, size.height * .18f); cubicTo(size.width * .7f, size.height * .08f, size.width * .58f, size.height * .17f, size.width * .5f, size.height * .27f) }
                drawPath(left, tint, style = Stroke(sw)); drawPath(right, tint, style = Stroke(sw))
                drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * .5f, size.height * .26f), androidx.compose.ui.geometry.Offset(size.width * .5f, size.height * .81f), sw)
            }
            "settings" -> {
                drawCircle(tint, size.minDimension * .30f, style = Stroke(sw))
                drawCircle(tint, size.minDimension * .10f, style = Stroke(sw))
                repeat(8) { i ->
                    val angle = Math.toRadians(i * 45.0)
                    val cx = size.width / 2; val cy = size.height / 2
                    val r1 = size.minDimension * .35f; val r2 = size.minDimension * .46f
                    drawLine(tint, androidx.compose.ui.geometry.Offset(cx + kotlin.math.cos(angle).toFloat() * r1, cy + kotlin.math.sin(angle).toFloat() * r1), androidx.compose.ui.geometry.Offset(cx + kotlin.math.cos(angle).toFloat() * r2, cy + kotlin.math.sin(angle).toFloat() * r2), sw, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
            "profile" -> {
                drawCircle(tint, size.minDimension * .17f, androidx.compose.ui.geometry.Offset(size.width * .5f, size.height * .31f), style = Stroke(sw))
                drawArc(tint, 180f, 180f, false, androidx.compose.ui.geometry.Offset(size.width * .17f, size.height * .45f), androidx.compose.ui.geometry.Size(size.width * .66f, size.height * .45f), style = Stroke(sw))
            }
        }
    }
}

@Composable
fun HomeBottomNavigation(selected: String, onHome: () -> Unit, onReports: () -> Unit, onGuide: () -> Unit, onSettings: () -> Unit) {
    val animationsEnabled = LocalAppAnimationsEnabled.current
    Surface(color = Color.Transparent, modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 12.dp).padding(bottom = 5.dp)) {
        Row(
            Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(31.dp)).clip(RoundedCornerShape(31.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = .96f)).padding(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple("home", R.string.nav_home, onHome),
                Triple("reports", R.string.nav_reports, onReports),
                Triple("guide", R.string.nav_guide, onGuide),
                Triple("settings", R.string.nav_settings, onSettings)
            )
            tabs.forEach { (key, labelRes, action) ->
                val active = selected == key
                val label = stringResource(labelRes)
                val bg by animateColorAsState(if (active) homeForest() else Color.Transparent, if (animationsEnabled) tween(220) else snap(), label = "${key}NavigationBackground")
                val fg by animateColorAsState(if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, if (animationsEnabled) tween(220) else snap(), label = "${key}NavigationForeground")
                Box(
                    Modifier.weight(1f).heightIn(min = 64.dp).clickable(onClick = action)
                        .testTag("home_nav_$key"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        Modifier.width(66.dp).heightIn(min = 64.dp).clip(RoundedCornerShape(25.dp)).background(bg).padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        HomeGlyph(key, Modifier.size(23.dp), fg)
                        Spacer(Modifier.height(3.dp))
                        Text(label, fontSize = if (key == "guide") 9.sp else 10.sp, lineHeight = 12.sp, color = fg, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun HomeDestinationPlaceholder(
    title: String,
    message: String,
    selected: String,
    onHome: () -> Unit,
    onReports: () -> Unit,
    onGuide: () -> Unit,
    onSettings: () -> Unit,
    onHistory: (() -> Unit)? = null
) {
    Scaffold(
        containerColor = homeIvory(),
        bottomBar = { HomeBottomNavigation(selected, onHome, onReports, onGuide, onSettings) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, fontSize = 25.sp, color = homeForest(), fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(message, color = homeMuted())
            if (onHistory != null) {
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = onHistory) { Text(stringResource(R.string.home_open_history)) }
            }
        }
    }
}

@Composable
private fun BellGlyph(modifier: Modifier = Modifier, tint: Color) {
    val description = stringResource(R.string.accessibility_notifications)
    Canvas(modifier.semantics { contentDescription = description }) {
        val sw = 1.8.dp.toPx()
        val p = Path().apply { moveTo(size.width * .2f, size.height * .76f); cubicTo(size.width * .32f, size.height * .64f, size.width * .24f, size.height * .42f, size.width * .34f, size.height * .25f); cubicTo(size.width * .46f, size.height * .05f, size.width * .7f, size.height * .12f, size.width * .76f, size.height * .33f); lineTo(size.width * .78f, size.height * .58f); lineTo(size.width * .9f, size.height * .76f); close() }
        drawPath(p, tint, style = Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * .18f, size.height * .78f), androidx.compose.ui.geometry.Offset(size.width * .91f, size.height * .78f), sw, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawArc(tint, 210f, 120f, false, androidx.compose.ui.geometry.Offset(size.width * .39f, size.height * .69f), androidx.compose.ui.geometry.Size(size.width * .22f, size.height * .25f), style = Stroke(sw))
    }
}

@Composable
private fun PersonGlyph(modifier: Modifier = Modifier, tint: Color) {
    val description = stringResource(R.string.accessibility_profile)
    Canvas(modifier.semantics { contentDescription = description }) {
        val sw = 1.9.dp.toPx()
        drawCircle(tint, size.minDimension * .17f, androidx.compose.ui.geometry.Offset(size.width * .5f, size.height * .31f), style = Stroke(sw))
        drawArc(tint, 180f, 180f, false, androidx.compose.ui.geometry.Offset(size.width * .17f, size.height * .45f), androidx.compose.ui.geometry.Size(size.width * .66f, size.height * .45f), style = Stroke(sw))
    }
}

@Composable
private fun ChartGlyph(modifier: Modifier = Modifier, tint: Color) = Canvas(modifier) {
    val sw = 2.dp.toPx()
    val widths = listOf(.2f, .2f, .2f)
    widths.forEachIndexed { i, w ->
        val x = size.width * (.12f + i * .28f); val h = size.height * (.4f + i * .24f)
        drawRoundRect(tint, androidx.compose.ui.geometry.Offset(x, size.height - h), androidx.compose.ui.geometry.Size(size.width * w, h), androidx.compose.ui.geometry.CornerRadius(sw))
    }
}

@Composable
private fun ClipboardGlyph(modifier: Modifier = Modifier, tint: Color) = Canvas(modifier) {
    val sw = 2.dp.toPx()
    drawRoundRect(tint, androidx.compose.ui.geometry.Offset(size.width * .18f, size.height * .18f), androidx.compose.ui.geometry.Size(size.width * .64f, size.height * .74f), androidx.compose.ui.geometry.CornerRadius(sw * 2), style = Stroke(sw))
    drawRoundRect(tint, androidx.compose.ui.geometry.Offset(size.width * .36f, size.height * .08f), androidx.compose.ui.geometry.Size(size.width * .28f, size.height * .19f), androidx.compose.ui.geometry.CornerRadius(sw * 1.5f), style = Stroke(sw))
    repeat(2) { i -> val y = size.height * (.48f + i * .19f); drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * .32f, y), androidx.compose.ui.geometry.Offset(size.width * .68f, y), sw) }
}

@Composable
private fun WeightGlyph(modifier: Modifier = Modifier, tint: Color) = Canvas(modifier) {
    val sw = 2.dp.toPx()
    drawArc(tint, 180f, 180f, false, androidx.compose.ui.geometry.Offset(size.width * .34f, size.height * .12f), androidx.compose.ui.geometry.Size(size.width * .32f, size.height * .3f), style = Stroke(sw))
    val bag = Path().apply { moveTo(size.width * .3f, size.height * .38f); lineTo(size.width * .16f, size.height * .82f); quadraticTo(size.width * .15f, size.height * .9f, size.width * .25f, size.height * .9f); lineTo(size.width * .75f, size.height * .9f); quadraticTo(size.width * .85f, size.height * .9f, size.width * .84f, size.height * .82f); lineTo(size.width * .7f, size.height * .38f); close() }
    drawPath(bag, tint, style = Stroke(sw))
    drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * .35f, size.height * .57f), androidx.compose.ui.geometry.Offset(size.width * .65f, size.height * .57f), sw)
}

@Composable
private fun CameraGlyph(modifier: Modifier = Modifier, tint: Color) {
    Canvas(modifier) {
        val sw = 2.dp.toPx()
        drawRoundRect(tint, androidx.compose.ui.geometry.Offset(size.width * .28f, size.height * .34f), androidx.compose.ui.geometry.Size(size.width * .44f, size.height * .40f), androidx.compose.ui.geometry.CornerRadius(sw * 2), style = Stroke(sw))
        drawRoundRect(tint, androidx.compose.ui.geometry.Offset(size.width * .40f, size.height * .24f), androidx.compose.ui.geometry.Size(size.width * .2f, size.height * .12f), androidx.compose.ui.geometry.CornerRadius(sw), style = Stroke(sw))
        drawCircle(tint, size.minDimension * .105f, androidx.compose.ui.geometry.Offset(size.width * .5f, size.height * .54f), style = Stroke(sw))
        drawCircle(tint, sw, androidx.compose.ui.geometry.Offset(size.width * .66f, size.height * .43f))
        val corners = listOf(
            Triple(.06f,.3f,.23f) to Triple(.3f,.06f,.23f), Triple(.7f,.06f,.94f) to Triple(.94f,.3f,.94f),
            Triple(.06f,.7f,.23f) to Triple(.3f,.94f,.23f), Triple(.7f,.94f,.94f) to Triple(.94f,.7f,.94f)
        )
        corners.forEach { (a,b) ->
            drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * a.first, size.height * a.second), androidx.compose.ui.geometry.Offset(size.width * a.third, size.height * a.second), sw)
            drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * b.first, size.height * b.second), androidx.compose.ui.geometry.Offset(size.width * b.first, size.height * b.third), sw)
        }
    }
}

@Composable
private fun ArrowGlyph(modifier: Modifier = Modifier, tint: Color) = Canvas(modifier) {
    val sw = 2.dp.toPx()
    drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * .12f, size.height * .5f), androidx.compose.ui.geometry.Offset(size.width * .84f, size.height * .5f), sw, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * .58f, size.height * .23f), androidx.compose.ui.geometry.Offset(size.width * .86f, size.height * .5f), sw, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(tint, androidx.compose.ui.geometry.Offset(size.width * .58f, size.height * .77f), androidx.compose.ui.geometry.Offset(size.width * .86f, size.height * .5f), sw, cap = androidx.compose.ui.graphics.StrokeCap.Round)
}

private fun previewInspections() = listOf(
    InspectionSummary("preview-1", System.currentTimeMillis(), "COMPLETED", 3),
    InspectionSummary("preview-2", System.currentTimeMillis(), "COMPLETED", 2),
    InspectionSummary("preview-3", System.currentTimeMillis(), "IN_PROGRESS", 1)
)

@Preview(name = "Home · Normal", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable private fun HomeNormalPreview() { OnionAITheme(dynamicColor = false) { HomeScreen({}, {}) } }

@Preview(name = "Home · Empty day", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable private fun HomeEmptyDayPreview() { OnionAITheme(dynamicColor = false) { HomeScreen({}, {}, recentInspections = emptyList()) } }

@Preview(name = "Home · Realistic metrics", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable private fun HomeMetricsPreview() { OnionAITheme(dynamicColor = false) { HomeScreen({}, {}, recentInspections = previewInspections().take(2)) } }

@Preview(name = "Home · Resume available", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable private fun HomeResumePreview() { OnionAITheme(dynamicColor = false) { HomeScreen({}, {}, recentInspections = previewInspections()) } }

@Preview(name = "Home · Compact phone", showBackground = true, device = "spec:width=360dp,height=740dp,dpi=420")
@Composable private fun HomeCompactPreview() { OnionAITheme(dynamicColor = false) { HomeScreen({}, {}) } }
