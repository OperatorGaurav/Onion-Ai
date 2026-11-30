package com.onionai.app.feature.startup

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class StartupPreferencesTest {
    private val temporaryDirectories = mutableListOf<File>()
    private val scopes = mutableListOf<CoroutineScope>()

    @After
    fun tearDown() {
        scopes.forEach(CoroutineScope::cancel)
        temporaryDirectories.forEach { directory -> directory.deleteRecursively() }
    }

    @Test
    fun freshStoreDefaultsToFalseAndReadingDoesNotMarkComplete() = runBlocking {
        val preferences = newPreferences()

        assertFalse(preferences.introCompleted.first())
        assertFalse(preferences.introCompleted.first())
    }

    @Test
    fun markIntroCompletedPersistsTrue() = runBlocking {
        val preferences = newPreferences()

        preferences.markIntroCompleted()

        assertTrue(preferences.introCompleted.first())
    }

    @Test
    fun completedPreferenceSurvivesDataStoreRecreation() = runBlocking {
        val directory = Files.createTempDirectory("onionai-startup-reopen-").toFile()
        temporaryDirectories += directory
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scopes += firstScope
        val firstStore = PreferenceDataStoreFactory.create(
            scope = firstScope,
            produceFile = { File(directory, "preferences.preferences_pb") }
        )
        DataStoreStartupPreferences(firstStore).markIntroCompleted()
        firstScope.cancel()

        val reopened = DataStoreStartupPreferences(newDataStore(directory))
        assertTrue(reopened.introCompleted.first())
    }

    @Test
    fun completionIsIdempotentAndDoesNotEmitDuplicateValues() = runBlocking {
        val preferences = newPreferences()
        val emissions = Channel<Boolean>(Channel.UNLIMITED)
        val collector = launch { preferences.introCompleted.collect(emissions::send) }

        try {
            assertFalse(withTimeout(FLOW_TIMEOUT_MILLIS) { emissions.receive() })
            preferences.markIntroCompleted()
            assertTrue(withTimeout(FLOW_TIMEOUT_MILLIS) { emissions.receive() })
            preferences.markIntroCompleted()
            preferences.markIntroCompleted()

            try {
                withTimeout(NO_DUPLICATE_WINDOW_MILLIS) { emissions.receive() }
                throw AssertionError("Repeated completion emitted an identical value")
            } catch (_: TimeoutCancellationException) {
                // The bounded observation window received no duplicate Boolean value.
            }
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun separateAbstractionsObserveTheSameSharedDataStore() = runBlocking {
        val dataStore = newDataStore()
        val first = DataStoreStartupPreferences(dataStore)
        val second = DataStoreStartupPreferences(dataStore)

        first.markIntroCompleted()

        assertTrue(first.introCompleted.first())
        assertTrue(second.introCompleted.first())
    }

    private fun newPreferences(): StartupPreferences = DataStoreStartupPreferences(newDataStore())

    private fun newDataStore(): DataStore<Preferences> = newDataStore(
        Files.createTempDirectory("onionai-startup-preferences-").toFile().also(temporaryDirectories::add)
    )

    private fun newDataStore(directory: File): DataStore<Preferences> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scopes += scope
        return PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(directory, "preferences.preferences_pb") }
        )
    }

    private companion object {
        const val FLOW_TIMEOUT_MILLIS = 5_000L
        const val NO_DUPLICATE_WINDOW_MILLIS = 100L
    }
}
