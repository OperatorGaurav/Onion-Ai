package com.onionai.app.feature.result

import android.content.Context
import androidx.annotation.StringRes
import com.onionai.app.R
import java.io.File
import org.json.JSONObject

/**
 * Keeps the AI result of each inspection on the phone (one small file per inspection),
 * so the Reports screen can show it later. Plain files avoid changing the database.
 */
object AnalysisStore {

    private fun fileFor(context: Context, inspectionId: String): File {
        val safeId = inspectionId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(File(context.filesDir, "analysis"), "$safeId.json")
    }

    fun save(context: Context, inspectionId: String, summary: AnalysisSummary) {
        runCatching {
            val file = fileFor(context, inspectionId)
            file.parentFile?.mkdirs()
            val counts = JSONObject()
            summary.detectionCounts.forEach { (label, count) -> counts.put(label, count) }
            val json = JSONObject()
                .put("photoCount", summary.photoCount)
                .put("analyzedPhotoCount", summary.analyzedPhotoCount)
                .put("totalDetections", summary.totalDetections)
                .put("lowConfidenceCount", summary.lowConfidenceCount)
                .put("averageConfidence", summary.averageConfidence?.toDouble() ?: -1.0)
                .put("detectionCounts", counts)
            file.writeText(json.toString())
        }
    }

    fun load(context: Context, inspectionId: String): AnalysisSummary? = runCatching {
        val file = fileFor(context, inspectionId)
        if (!file.isFile) return null
        val json = JSONObject(file.readText())
        val countsJson = json.getJSONObject("detectionCounts")
        val counts = linkedMapOf<String, Int>()
        countsJson.keys().forEach { key -> counts[key] = countsJson.getInt(key) }
        val average = json.getDouble("averageConfidence").toFloat()
        AnalysisSummary(
            photoCount = json.getInt("photoCount"),
            analyzedPhotoCount = json.getInt("analyzedPhotoCount"),
            detectionCounts = counts,
            totalDetections = json.getInt("totalDetections"),
            averageConfidence = average.takeIf { it >= 0f },
            lowConfidenceCount = json.getInt("lowConfidenceCount")
        )
    }.getOrNull()
}

/** Translated name for a model label, or null for labels without a proper name (e.g. "0", "1"). */
@StringRes
fun detectionLabelRes(label: String): Int? = when (label) {
    "healthy" -> R.string.result_class_healthy
    "damaged" -> R.string.result_class_damaged
    "rotten" -> R.string.result_class_rotten
    "sprouted" -> R.string.result_class_sprouted
    else -> null
}
