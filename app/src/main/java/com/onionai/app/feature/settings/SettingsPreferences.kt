package com.onionai.app.feature.settings

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore("onionai_settings")

data class SettingsValues(
    val theme: String = "system",
    val animations: Boolean = true,
    val defaultFlashOn: Boolean = false,
    val exportFormat: String = "ask",
    val reportLanguage: String = "app",
    val dateFormat: String = "dd/MM/yyyy"
)

class SettingsPreferences(private val context: Context) {
    val values: Flow<SettingsValues> = context.applicationContext.settingsStore.data.map { p ->
        SettingsValues(p[THEME] ?: "system", p[ANIMATIONS] ?: true, p[FLASH] ?: false,
            p[FORMAT] ?: "ask", p[LANGUAGE] ?: "app", p[DATE] ?: "dd/MM/yyyy")
    }
    suspend fun setTheme(value: String) = context.applicationContext.settingsStore.edit { it[THEME] = value }
    suspend fun setAnimations(value: Boolean) = context.applicationContext.settingsStore.edit { it[ANIMATIONS] = value }
    suspend fun setDefaultFlashOn(value: Boolean) = context.applicationContext.settingsStore.edit { it[FLASH] = value }
    suspend fun setExportFormat(value: String) = context.applicationContext.settingsStore.edit { it[FORMAT] = value }
    suspend fun setReportLanguage(value: String) = context.applicationContext.settingsStore.edit { it[LANGUAGE] = value }
    suspend fun setDateFormat(value: String) = context.applicationContext.settingsStore.edit { it[DATE] = value }
    private companion object {
        val THEME = stringPreferencesKey("theme")
        val ANIMATIONS = booleanPreferencesKey("animations")
        val FLASH = booleanPreferencesKey("default_flash_on")
        val FORMAT = stringPreferencesKey("report_export_format")
        val LANGUAGE = stringPreferencesKey("report_language")
        val DATE = stringPreferencesKey("report_date_format")
    }
}
