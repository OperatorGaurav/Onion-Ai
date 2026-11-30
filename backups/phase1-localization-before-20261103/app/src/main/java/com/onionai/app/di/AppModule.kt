package com.onionai.app.di

import android.content.Context
import android.graphics.Bitmap
import android.util.Size
import androidx.room.Room
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.onionai.app.core.camera.CameraController
import com.onionai.app.core.camera.FlashMode
import com.onionai.app.core.database.InspectionDatabase
import com.onionai.app.core.database.InspectionRepository
import com.onionai.app.core.database.RoomInspectionRepository
import com.onionai.app.core.database.ReportsRepository
import com.onionai.app.core.database.RoomReportsRepository
import com.onionai.app.core.database.MIGRATION_1_2
import com.onionai.app.feature.reports.ReportsViewModel
import com.onionai.app.core.ml.InferenceEngine
import com.onionai.app.core.ml.InputSpec
import com.onionai.app.core.ml.ModelMetadata
import com.onionai.app.core.ml.ModelOutput
import com.onionai.app.feature.history.HistoryViewModel
import com.onionai.app.feature.home.HomeViewModel
import com.onionai.app.feature.result.ResultViewModel
import com.onionai.app.feature.scan.ScanViewModel
import com.onionai.app.feature.startup.StartupPreferences
import com.onionai.app.feature.startup.createStartupPreferences
import com.onionai.app.feature.startup.StartupViewModel

/**
 * Manual dependency injection container for Phase 1.
 * No DI framework (Hilt/Koin) - per Architecture decision, manual constructor injection
 * is sufficient for current scope (4 screens + 2 interface stubs).
 * 
 * This will be replaced when dependency graph complexity justifies a framework.
 */
class AppModule(context: Context) {
    val startupPreferences: StartupPreferences = createStartupPreferences(context.applicationContext)
    val database: InspectionDatabase = Room.databaseBuilder(
        context.applicationContext,
        InspectionDatabase::class.java,
        "onionai-inspections.db"
    ).addMigrations(MIGRATION_1_2).build()
    val inspectionRepository: InspectionRepository = RoomInspectionRepository(database.inspectionDao())
    val reportsRepository: ReportsRepository = RoomReportsRepository(database.inspectionDao())

    // Interface stubs - implementations come in later phases
    private val cameraController: CameraController = object : CameraController {
        override fun startPreview(surfaceProvider: Any) {}
        override fun stopPreview() {}
        override fun captureImage(onImageCaptured: (Bitmap) -> Unit, onError: (Throwable) -> Unit) {}
        override fun setFlashMode(mode: FlashMode) {}
        override fun getFlashMode(): FlashMode = FlashMode.OFF
        override fun isCameraReady(): Boolean = false
        override fun release() {}
    }

    private val inferenceEngine: InferenceEngine = object : InferenceEngine {
        override fun analyze(inputImage: Bitmap): ModelOutput =
            ModelOutput(emptyList(), null, emptyList(), emptyList(), emptyList())
        override fun warmup() {}
        override fun release() {}
        override fun getModelMetadata(): ModelMetadata =
            ModelMetadata("stub", Size(0, 0), emptyList(), false, "stub")
        override fun getInputSpec(): InputSpec =
            InputSpec(Size(0, 0), floatArrayOf(), floatArrayOf(), false)
    }

    fun provideHomeViewModel(): HomeViewModel = HomeViewModel(inspectionRepository)
    fun provideStartupViewModel(): StartupViewModel =
        StartupViewModel(startupPreferences, inspectionRepository)
    fun provideScanViewModel(inspectionId: String): ScanViewModel =
        ScanViewModel(inspectionRepository, inspectionId)
    fun provideResultViewModel(): ResultViewModel = ResultViewModel()
    fun provideHistoryViewModel(): HistoryViewModel = HistoryViewModel(inspectionRepository)
    fun provideReportsViewModel(): ReportsViewModel = ReportsViewModel(reportsRepository, inspectionRepository)
    fun provideCameraController(): CameraController = cameraController
    fun provideInferenceEngine(): InferenceEngine = inferenceEngine
}

/**
 * ViewModelProvider.Factory for manual DI with ViewModels.
 * Usage: viewModel(factory = AppViewModelFactory(appModule))
 */
class AppViewModelFactory(
    private val appModule: AppModule,
    private val inspectionId: String? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when (modelClass) {
            HomeViewModel::class.java -> appModule.provideHomeViewModel() as T
            StartupViewModel::class.java -> appModule.provideStartupViewModel() as T
            ScanViewModel::class.java -> appModule.provideScanViewModel(
                requireNotNull(inspectionId) { "ScanViewModel requires an inspection ID" }
            ) as T
            ResultViewModel::class.java -> appModule.provideResultViewModel() as T
            HistoryViewModel::class.java -> appModule.provideHistoryViewModel() as T
            ReportsViewModel::class.java -> appModule.provideReportsViewModel() as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }
}
