package com.onionai.app.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.onionai.app.core.database.InspectionRepository
import com.onionai.app.core.database.InspectionSummary
import com.onionai.app.core.localization.UiError
import kotlinx.coroutines.flow.Flow

class HomeViewModel(private val repository: InspectionRepository) : ViewModel() {
    val inspections: Flow<List<InspectionSummary>> = repository.observeInspections()

    var isStartingInspection by mutableStateOf(false)
        private set

    var startErrorMessage by mutableStateOf<UiError?>(null)
        private set

    suspend fun startInspection(): String? {
        if (isStartingInspection) return null
        isStartingInspection = true
        startErrorMessage = null
        return try {
            repository.createInspection()
        } catch (_: Exception) {
            startErrorMessage = UiError.HOME_INSPECTION_SAVE
            null
        } finally {
            isStartingInspection = false
        }
    }
}
