package com.onionai.app.navigation

sealed interface OnionAIDestination {
    val route: String

    data object Home : OnionAIDestination {
        override val route = "home"
    }

    data object Profile : OnionAIDestination { override val route = "profile" }

    data object Scan : OnionAIDestination {
        override val route = "scan/{inspectionId}?defaultFlash={defaultFlash}"

        fun forInspection(inspectionId: String, defaultFlash: Boolean = false): String = "scan/$inspectionId?defaultFlash=$defaultFlash"
    }

    data object Result : OnionAIDestination {
        override val route = "result/{inspectionId}"

        fun forInspection(inspectionId: String): String = "result/$inspectionId"
    }

    data object History : OnionAIDestination {
        override val route = "history"
    }

    data object Reports : OnionAIDestination { override val route = "reports" }
    data object Guide : OnionAIDestination { override val route = "guide" }
    data object Settings : OnionAIDestination { override val route = "settings" }
    data object Notifications : OnionAIDestination { override val route = "notifications" }
    data object SettingsAppearance : OnionAIDestination { override val route = "settings/appearance" }
    data object SettingsLanguage : OnionAIDestination { override val route = "settings/language" }
    data object SettingsInspection : OnionAIDestination { override val route = "settings/inspection" }
    data object SettingsReports : OnionAIDestination { override val route = "settings/reports" }
    data object SettingsStorage : OnionAIDestination { override val route = "settings/storage" }
    data object SettingsPrivacy : OnionAIDestination { override val route = "settings/privacy" }
    data object SettingsAbout : OnionAIDestination { override val route = "settings/about" }
}
