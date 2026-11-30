package com.onionai.app.feature.history

import com.onionai.app.FakeInspectionRepository
import com.onionai.app.core.database.InspectionSummary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryViewModelTest {
    @Test
    fun exposesPersistentInspectionSummariesFromRepository() = runBlocking {
        val repository = FakeInspectionRepository()
        val viewModel = HistoryViewModel(repository)
        assertEquals(emptyList<InspectionSummary>(), viewModel.inspections.first())

        val id = repository.createInspection()
        repository.saveCapture(
            com.onionai.app.core.database.CaptureRecord(
                id = "capture-1", inspectionId = id, filePath = "/capture.jpg",
                capturedAtMillis = 10L, width = 640, height = 480, exifRotationDegrees = 90
            )
        )

        val summary = viewModel.inspections.first().single()
        assertEquals(id, summary.id)
        assertEquals(1, summary.captureCount)
    }
}
