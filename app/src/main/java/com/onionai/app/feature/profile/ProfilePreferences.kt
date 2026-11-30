package com.onionai.app.feature.profile

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.profileStore by preferencesDataStore("onionai_profile")

data class ProfileValues(
    val fullName: String = "OnionAI User",
    val role: String = "Onion Quality Inspector",
    val organization: String = "",
    val location: String = "",
    val photoFile: String = ""
)

class ProfilePreferences(context: Context) {
    private val appContext = context.applicationContext

    val values: Flow<ProfileValues> = appContext.profileStore.data.map { prefs ->
        ProfileValues(
            fullName = prefs[NAME] ?: "OnionAI User",
            role = prefs[ROLE] ?: "Onion Quality Inspector",
            organization = prefs[ORGANIZATION] ?: "",
            location = prefs[LOCATION] ?: "",
            photoFile = prefs[PHOTO] ?: ""
        )
    }

    suspend fun save(values: ProfileValues) {
        appContext.profileStore.edit { prefs ->
            prefs[NAME] = values.fullName
            prefs[ROLE] = values.role
            prefs[ORGANIZATION] = values.organization
            prefs[LOCATION] = values.location
        }
    }

    suspend fun savePhoto(fileName: String) {
        appContext.profileStore.edit { it[PHOTO] = fileName }
    }

    private companion object {
        val NAME = stringPreferencesKey("full_name")
        val ROLE = stringPreferencesKey("role")
        val ORGANIZATION = stringPreferencesKey("organization")
        val LOCATION = stringPreferencesKey("location")
        val PHOTO = stringPreferencesKey("photo_file")
    }
}
