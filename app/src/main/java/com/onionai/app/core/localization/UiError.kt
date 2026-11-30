package com.onionai.app.core.localization

import androidx.annotation.StringRes
import com.onionai.app.R

/** Stable, locale-independent error identifiers. Resolve them to resources only in the UI. */
enum class UiError(@StringRes val messageRes: Int) {
    HOME_INSPECTION_SAVE(R.string.error_home_inspection_save),
    STARTUP_DATA_LOAD(R.string.error_startup_data_load),
    INTRO_SAVE(R.string.error_intro_save),
    INSPECTION_NOT_ACTIVE(R.string.error_inspection_not_active),
    INSPECTION_STATUS_UNCHANGED(R.string.error_inspection_status_unchanged),
    INSPECTION_STATUS_SAVE(R.string.error_inspection_status_save),
    CAPTURE_FAILED(R.string.error_capture_failed),
    CAPTURE_STORAGE_CREATE(R.string.error_capture_storage_create),
    CAPTURE_IMAGE_UNREADABLE(R.string.error_capture_image_unreadable),
    CAPTURE_HISTORY_SAVE(R.string.error_capture_history_save),
    CAPTURE_HISTORY_SAVE_AND_CLEANUP(R.string.error_capture_history_save_cleanup),
    CAMERA_UNAVAILABLE(R.string.error_camera_unavailable),
    CAMERA_START(R.string.error_camera_start),
    REPORT_NUMBER_REQUIRED(R.string.error_report_number_required),
    REPORT_NUMBER_DUPLICATE(R.string.error_report_number_duplicate),
    REPORT_UPDATE_FAILED(R.string.error_report_update_failed),
    EXPORT_OPEN_FAILED(R.string.error_export_open_failed),
    EXPORT_FAILED(R.string.error_export_failed)
}
