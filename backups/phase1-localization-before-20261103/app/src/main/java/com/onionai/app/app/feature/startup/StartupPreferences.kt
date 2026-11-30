package com.onionai.app.feature.startup

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Persistent, UI-independent state needed by a future startup coordinator. */
interface StartupPreferences {
    val introCompleted: Flow<Boolean>

    suspend fun markIntroCompleted()
}

/** Reads and writes the intro-completion flag through the application's shared DataStore. */
class DataStoreStartupPreferences internal constructor(
    private val dataStore: DataStore<Preferences>
) : StartupPreferences {
    override val introCompleted: Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[INTRO_COMPLETED_KEY] ?: false }
        .distinctUntilChanged()

    override suspend fun markIntroCompleted() {
        dataStore.edit { preferences -> preferences[INTRO_COMPLETED_KEY] = true }
    }

    private companion object {
        val INTRO_COMPLETED_KEY = booleanPreferencesKey("intro_completed")
    }
}

// This top-level delegate creates one DataStore for this file and application Context.
private val Context.onionAiStartupDataStore by preferencesDataStore(
    name = "onionai_startup_preferences"
)

/** The application-level module is the only production entry point for this shared store. */
fun createStartupPreferences(context: Context): StartupPreferences =
    DataStoreStartupPreferences(context.applicationContext.onionAiStartupDataStore)
