package com.onionai.app.di

import android.content.Context
import android.graphics.Bitmap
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
import com.onionai.app.core.database.MIGRATION_2_3
import com.onionai.app.core.database.NotificationsRepository
import com.onionai.app.core.database.RoomNotificationsRepository
import com.onionai.app.feature.reports.ReportsViewModel
import com.onionai.app.core.ml.InferenceEngine
import com.onionai.app.core.ml.TfliteInferenceEngine
import com.onionai.app.feature.history.HistoryViewModel
import com.onionai.app.feature.home.HomeViewModel
import com.onionai.app.feature.result.ResultViewModel
import com.onionai.app.feature.scan.ScanViewModel
import com.onionai.app.feature.startup.StartupPreferences
import com.onionai.app.feature.startup.createStartupPreferences
import com.onionai.app.feature.startup.StartupViewModel
import com.onionai.app.feature.notifications.NotificationViewModel

/**
 * Manual dependency injection container for Phase 1.
 * No DI framework (Hilt/Koin) - per Architecture decision, manual constructor injection
 * is sufficient for current scope (4 screens + a camera stub and the on-device inference engine).
 * 
 * This will be replaced when dependency graph complexity justifies a framework.
 */
class AppModule(context: Context) {
    private val appContext: Context = context.applicationContext
    val startupPreferences: StartupPreferences = createStartupPreferences(context.applicationContext)
    val database: InspectionDatabase = Room.databaseBuilder(
        context.applicationContext,
        InspectionDatabase::class.java,
        "onionai-inspections.db"
    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
    val inspectionRepository: InspectionRepository = RoomInspectionRepository(database.inspectionDao())
    val reportsRepository: ReportsRepository = RoomReportsRepository(database.inspectionDao())
    val notificationsRepository: NotificationsRepository = RoomNotificationsRepository(database.inspectionDao())

    // Camera interface stub - implementation comes in a later phase
    private val cameraController: CameraController = object : CameraController {
        override fun startPreview(surfaceProvider: Any) {}
        override fun stopPreview() {}
        override fun captureImage(onImageCaptured: (Bitmap) -> Unit, onError: (Throwable) -> Unit) {}
        override fun setFlashMode(mode: FlashMode) {}
        override fun getFlashMode(): FlashMode = FlashMode.OFF
        override fun isCameraReady(): Boolean = false
        override fun release() {}
    }

    // Real on-device AI: YOLOv8n onion model (assets/onion_model.tflite), loaded on first use.
    private val inferenceEngine: InferenceEngine = TfliteInferenceEngine(context.applicationContext)

    fun provideHomeViewModel(): HomeViewModel = HomeViewModel(inspectionRepository)
    fun provideStartupViewModel(): StartupViewModel =
        StartupViewModel(startupPreferences, inspectionRepository)
    fun provideScanViewModel(inspectionId: String): ScanViewModel =
        ScanViewModel(inspectionRepository, inspectionId)
    fun provideResultViewModel(inspectionId: String): ResultViewModel =
        ResultViewModel(inspectionRepository, inferenceEngine, inspectionId, appContext)
    fun provideHistoryViewModel(): HistoryViewModel = HistoryViewModel(inspectionRepository)
    fun provideReportsViewModel(): ReportsViewModel = ReportsViewModel(reportsRepository, inspectionRepository)
    fun provideNotificationViewModel(): NotificationViewModel = NotificationViewModel(notificationsRepository)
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
            ResultViewModel::class.java -> appModule.provideResultViewModel(
                requireNotNull(inspectionId) { "ResultViewModel requires an inspection ID" }
            ) as T
            HistoryViewModel::class.java -> appModule.provideHistoryViewModel() as T
            ReportsViewModel::class.java -> appModule.provideReportsViewModel() as T
            NotificationViewModel::class.java -> appModule.provideNotificationViewModel() as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
        }
    }
}
