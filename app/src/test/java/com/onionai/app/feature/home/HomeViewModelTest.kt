package com.onionai.app.feature.home

import com.onionai.app.FakeInspectionRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class HomeViewModelTest {

    @Test
    fun testViewModelCreation() {
        val viewModel = HomeViewModel(FakeInspectionRepository())
        assertNotNull(viewModel)
    }

    @Test
    fun startingInspectionCreatesARecordInTheRepository() = runBlocking {
        val repository = FakeInspectionRepository()
        val viewModel = HomeViewModel(repository)

        val inspectionId = viewModel.startInspection()

        assertNotNull(inspectionId)
        assertEquals(inspectionId, repository.getInspection(inspectionId!!)?.inspection?.id)
    }
}
