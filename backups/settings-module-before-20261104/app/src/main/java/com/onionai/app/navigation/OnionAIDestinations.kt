package com.onionai.app.navigation

sealed interface OnionAIDestination {
    val route: String

    data object Home : OnionAIDestination {
        override val route = "home"
    }

    data object Scan : OnionAIDestination {
        override val route = "scan/{inspectionId}"

        fun forInspection(inspectionId: String): String = "scan/$inspectionId"
    }

    data object Result : OnionAIDestination {
        override val route = "result"
    }

    data object History : OnionAIDestination {
        override val route = "history"
    }

    data object Reports : OnionAIDestination { override val route = "reports" }
    data object Guide : OnionAIDestination { override val route = "guide" }
    data object Settings : OnionAIDestination { override val route = "settings" }
}
