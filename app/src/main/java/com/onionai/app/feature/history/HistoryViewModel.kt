package com.onionai.app.feature.history

import androidx.lifecycle.ViewModel
import com.onionai.app.core.database.InspectionRepository
import com.onionai.app.core.database.InspectionSummary
import kotlinx.coroutines.flow.Flow

class HistoryViewModel(repository: InspectionRepository) : ViewModel() {
    val inspections: Flow<List<InspectionSummary>> = repository.observeInspections()
}
