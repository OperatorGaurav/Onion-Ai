package com.onionai.app.feature.profile

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ProfileScreenTest {
    @get:Rule val composeRule = createComposeRule()
    private val preferences by lazy {
        ProfilePreferences(ApplicationProvider.getApplicationContext<Context>())
    }

    @Before
    fun resetProfile() = runBlocking { preferences.save(ProfileValues()) }

    @After
    fun restoreProfile() = runBlocking { preferences.save(ProfileValues()) }

    @Test
    fun requiredNameValidationAndProfileFieldsCanBeSaved() {
        composeRule.setContent { ProfileScreen({}, {}, {}, {}) }
        composeRule.onNodeWithTag("profile_edit").performClick()

        composeRule.onNodeWithTag("profile_name").performTextReplacement("")
        composeRule.onNodeWithTag("profile_save").performClick()
        composeRule.onNodeWithText("Full name is required").assertIsDisplayed()

        composeRule.onNodeWithTag("profile_name").performTextReplacement("Asha Patel")
        composeRule.onNodeWithTag("profile_role").performTextReplacement("Field Inspector")
        composeRule.onNodeWithTag("profile_organization").performTextReplacement("Harvest Co-op")
        composeRule.onNodeWithTag("profile_location").performTextReplacement("Nashik")
        composeRule.onNodeWithTag("profile_save").performClick()

        composeRule.onAllNodesWithText("Asha Patel").assertCountEquals(2)
        composeRule.onAllNodesWithText("Field Inspector").assertCountEquals(2)
        composeRule.onNodeWithText("Harvest Co-op").assertIsDisplayed()
        composeRule.onNodeWithText("Nashik").assertIsDisplayed()

        val persisted = runBlocking { preferences.values.first() }
        assertEquals("Asha Patel", persisted.fullName)
        assertEquals("Field Inspector", persisted.role)
        assertEquals("Harvest Co-op", persisted.organization)
        assertEquals("Nashik", persisted.location)
    }
}
