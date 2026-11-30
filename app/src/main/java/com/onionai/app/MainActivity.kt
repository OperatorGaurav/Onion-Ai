package com.onionai.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.isSystemInDarkTheme
import com.onionai.app.ui.theme.OnionAITheme
import com.onionai.app.feature.startup.StartupRoot
import com.onionai.app.feature.settings.SettingsPreferences
import com.onionai.app.feature.settings.SettingsValues

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings = remember { SettingsPreferences(this) }
            val values by settings.values.collectAsState(initial = SettingsValues())
            val darkTheme = when (values.theme) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }
            OnionAITheme(darkTheme = darkTheme, dynamicColor = false, animationsEnabled = values.animations) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.background,
                    contentColor = androidx.compose.material3.MaterialTheme.colorScheme.onBackground
                ) {
                    StartupRoot()
                }
            }
        }
    }
}
