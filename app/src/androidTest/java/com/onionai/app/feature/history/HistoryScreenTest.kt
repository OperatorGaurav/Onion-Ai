package com.onionai.app.feature.history

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.onionai.app.core.database.CaptureRecord
import com.onionai.app.core.database.InspectionDatabase
import com.onionai.app.core.database.InspectionRecord
import com.onionai.app.core.database.RoomInspectionRepository
import com.onionai.app.ui.theme.OnionAITheme
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {
    @get:Rule val composeRule = createComposeRule()
    private lateinit var database: InspectionDatabase
    private lateinit var repository: RoomInspectionRepository
    private var selectedInspection: String? = null

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, InspectionDatabase::class.java).build()
        repository = RoomInspectionRepository(database.inspectionDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun emptyHistoryAndPersistedInspectionAreShownAndOpenable() {
        val inspectionId = "history-${UUID.randomUUID()}"
        composeRule.setContent {
            OnionAITheme {
                HistoryScreen(HistoryViewModel(repository), {}, { selectedInspection = it })
            }
        }
        composeRule.onNodeWithText("No inspections yet").assertIsDisplayed()

        runBlocking {
            database.inspectionDao().insertInspection(
                InspectionRecord(inspectionId, 123456L, "IN_PROGRESS")
            )
            repository.saveCapture(
                CaptureRecord("capture-$inspectionId", inspectionId, "/missing/image.jpg", 123500L, 640, 480, 90)
            )
        }
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithContentDescription("Open inspection $inspectionId")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("1 capture(s) · Not graded").assertIsDisplayed()
        composeRule.onNodeWithText("In progress").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Open inspection $inspectionId").performClick()
        assertEquals(inspectionId, selectedInspection)
    }
}
