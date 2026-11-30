package com.onionai.app.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onionai.app.core.database.InspectionRepository
import com.onionai.app.core.database.ReportRecord
import com.onionai.app.core.database.ReportsRepository
import com.onionai.app.core.database.ReportUpdateError
import com.onionai.app.core.database.ReportUpdateException
import com.onionai.app.core.localization.UiError
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ReportsViewModel(private val reports: ReportsRepository, private val inspections: InspectionRepository) : ViewModel() {
    val items = reports.observeReports().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    init { viewModelScope.launch { reports.ensureCompletedReports() } }
    suspend fun inspection(id: String) = inspections.getInspection(id)
    fun save(report: ReportRecord, done: (UiError?) -> Unit) = viewModelScope.launch {
        val result = reports.update(report)
        val error = when ((result.exceptionOrNull() as? ReportUpdateException)?.error) {
            ReportUpdateError.NUMBER_REQUIRED -> UiError.REPORT_NUMBER_REQUIRED
            ReportUpdateError.NUMBER_IN_USE -> UiError.REPORT_NUMBER_DUPLICATE
            ReportUpdateError.UPDATE_FAILED, null -> if (result.isFailure) UiError.REPORT_UPDATE_FAILED else null
        }
        done(error)
    }
    fun delete(ids: List<String>) = viewModelScope.launch { reports.delete(ids) }
    fun deleteAll() = viewModelScope.launch { reports.deleteAll() }
}
