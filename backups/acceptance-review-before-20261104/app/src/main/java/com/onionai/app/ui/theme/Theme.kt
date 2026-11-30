package com.onionai.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9AD6A8),
    secondary = Secondary,
    tertiary = Tertiary,
    onPrimary = Color(0xFF00391B),
    onSecondary = OnSecondary,
    onTertiary = OnTertiary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiaryContainer = TertiaryContainer,
    onTertiaryContainer = OnTertiaryContainer,
    error = GradeFail,
    onError = Color.White,
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF111A14),
    onBackground = Color(0xFFE1E9DF),
    surface = Color(0xFF1A251E),
    onSurface = Color(0xFFE1E9DF),
    surfaceVariant = Color(0xFF344238),
    onSurfaceVariant = Color(0xFFC1CEC2)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF075B32),
    secondary = Secondary,
    tertiary = Tertiary,
    onPrimary = OnPrimary,
    onSecondary = OnSecondary,
    onTertiary = OnTertiary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiaryContainer = TertiaryContainer,
    onTertiaryContainer = OnTertiaryContainer,
    error = GradeFail,
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFFAF7EF),
    onBackground = Color(0xFF1A2028),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF1A2028),
    surfaceVariant = Color(0xFFEAF3D8),
    onSurfaceVariant = Color(0xFF4A554B)
)

// CompositionLocal to access colorScheme from OnionAITheme
private val LocalOnionAIColorScheme = compositionLocalOf { LightColorScheme }
val LocalAppAnimationsEnabled = compositionLocalOf { true }

@Composable
fun OnionAITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalOnionAIColorScheme provides colorScheme, LocalAppAnimationsEnabled provides animationsEnabled) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

// Extension to access OnionAI colorScheme from anywhere in composition
@Composable
fun onionAIColorScheme(): androidx.compose.material3.ColorScheme = LocalOnionAIColorScheme.current
