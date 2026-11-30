package com.onionai.app.feature.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.onionai.app.core.database.CaptureRecord
import com.onionai.app.core.database.InspectionRecord
import com.onionai.app.core.database.InspectionRepository
import com.onionai.app.core.database.InspectionSummary
import com.onionai.app.core.database.InspectionWithCaptures
import com.onionai.app.core.database.INSPECTION_STATUS_COMPLETED
import com.onionai.app.core.database.INSPECTION_STATUS_IN_PROGRESS
import com.onionai.app.ui.theme.OnionAITheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

@Composable
private fun ScanPreview(status: String, captures: List<CaptureRecord>) {
    val inspection = remember(status, captures) {
        InspectionWithCaptures(
            inspection = InspectionRecord("preview-inspection", 1_793_424_000_000L, status),
            captures = captures
        )
    }
    val viewModel = remember(inspection) {
        ScanViewModel(PreviewInspectionRepository(inspection), inspection.inspection.id).apply {
            updateInspection(inspection)
        }
    }
    OnionAITheme(dynamicColor = false) {
        ScanPlaceholderScreen(viewModel = viewModel, previewMode = true)
    }
}

@Preview(name = "Scan · Camera layout", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable
private fun ScanCameraLayoutPreview() {
    ScanPreview(INSPECTION_STATUS_IN_PROGRESS, emptyList())
}

@Preview(name = "Scan · Read-only inspection", showBackground = true, device = "spec:width=393dp,height=852dp,dpi=440")
@Composable
private fun ScanReadOnlyPreview() {
    ScanPreview(
        INSPECTION_STATUS_COMPLETED,
        listOf(
            CaptureRecord(
                id = "preview-capture",
                inspectionId = "preview-inspection",
                filePath = "preview-only/no-image-loaded",
                capturedAtMillis = 1_793_424_000_000L,
                width = 3024,
                height = 4032,
                exifRotationDegrees = 90
            )
        )
    )
}

/** A fixed in-memory repository used only by Scan's Compose previews. */
private class PreviewInspectionRepository(
    private val inspection: InspectionWithCaptures
) : InspectionRepository {
    override fun observeInspections(): Flow<List<InspectionSummary>> = flowOf(emptyList())

    override fun observeInspection(inspectionId: String): Flow<InspectionWithCaptures?> = flowOf(inspection)

    override suspend fun createInspection(): String = inspection.inspection.id

    override suspend fun saveCapture(capture: CaptureRecord): Boolean = false

    override suspend fun updateInspectionStatus(inspectionId: String, status: String): Boolean = false

    override suspend fun getInspection(inspectionId: String): InspectionWithCaptures = inspection
}
