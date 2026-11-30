package com.onionai.app.feature.result

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onionai.app.core.database.InspectionRepository
import com.onionai.app.core.ml.InferenceEngine
import com.onionai.app.feature.scan.decodeReviewImage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Detections below this confidence are flagged for manual review (spec: never fake certainty). */
const val LOW_CONFIDENCE_THRESHOLD = 0.5f

/** What the AI found across all photos of one inspection. */
data class AnalysisSummary(
    val photoCount: Int,
    val analyzedPhotoCount: Int,
    /** Model label (e.g. "healthy", "rotten") -> number of detections. */
    val detectionCounts: Map<String, Int>,
    val totalDetections: Int,
    val averageConfidence: Float?,
    val lowConfidenceCount: Int
)

sealed interface ResultState {
    data object Loading : ResultState
    data class Ready(val summary: AnalysisSummary) : ResultState
    data object Failed : ResultState
}

class ResultViewModel(
    private val repository: InspectionRepository,
    private val inferenceEngine: InferenceEngine,
    private val inspectionId: String,
    private val appContext: Context
) : ViewModel() {

    var state by mutableStateOf<ResultState>(ResultState.Loading)
        private set

    init {
        analyze()
    }

    fun analyze() {
        state = ResultState.Loading
        viewModelScope.launch(Dispatchers.Default) {
            state = try {
                ResultState.Ready(runAnalysis())
            } catch (_: Exception) {
                ResultState.Failed
            }
        }
    }

    private suspend fun runAnalysis(): AnalysisSummary {
        val captures = repository.getInspection(inspectionId)?.captures.orEmpty()
        val counts = linkedMapOf<String, Int>()
        val scores = mutableListOf<Float>()
        var analyzed = 0

        for (capture in captures) {
            val bitmap = decodeReviewImage(File(capture.filePath)) ?: continue
            try {
                val output = inferenceEngine.analyze(bitmap)
                analyzed++
                output.classNames.forEach { label -> counts[label] = (counts[label] ?: 0) + 1 }
                scores += output.scores
            } finally {
                bitmap.recycle()
            }
        }
        if (captures.isNotEmpty() && analyzed == 0) error("No photo could be analyzed")

        val summary = AnalysisSummary(
            photoCount = captures.size,
            analyzedPhotoCount = analyzed,
            detectionCounts = counts,
            totalDetections = scores.size,
            averageConfidence = scores.takeIf { it.isNotEmpty() }?.average()?.toFloat(),
            lowConfidenceCount = scores.count { it < LOW_CONFIDENCE_THRESHOLD }
        )
        // Keep the result so the Reports screen can show it later.
        AnalysisStore.save(appContext, inspectionId, summary)
        return summary
    }

    override fun onCleared() {
        super.onCleared()
        inferenceEngine.release()
    }
}
