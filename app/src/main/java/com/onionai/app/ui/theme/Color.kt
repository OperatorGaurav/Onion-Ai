package com.onionai.app.ui.theme

import androidx.compose.ui.graphics.Color

// OnionAI Brand Colors - per Design.md §4.1
// Primary: Deep purple for main actions
val Primary = Color(0xFF6650A4)
val OnPrimary = Color.White
val PrimaryContainer = Color(0xFFEADDFF)
val OnPrimaryContainer = Color(0xFF21005D)

// Secondary: Muted purple for secondary actions
val Secondary = Color(0xFF625B71)
val OnSecondary = Color.White
val SecondaryContainer = Color(0xFFE8DEF8)
val OnSecondaryContainer = Color(0xFF1D192B)

// Tertiary: Pink accent for highlights
val Tertiary = Color(0xFF7D5260)
val OnTertiary = Color.White
val TertiaryContainer = Color(0xFFFFD8E4)
val OnTertiaryContainer = Color(0xFF31111D)

// Grade colors - semantic, not M3 roles (Design.md §4.1)
val GradePass = Color(0xFF2E7D32)       // Green - Pass/Good
val GradeConditional = Color(0xFFF57F17) // Amber - Conditional/Review
val GradeFail = Color(0xFFC62828)        // Red - Fail

// Uncertainty flag colors (Design.md §5)
val FlagWarning = Color(0xFFF57F17)      // Amber - warnings
val FlagInfo = Color(0xFF1976D2)         // Blue - info
val FlagCritical = Color(0xFFC62828)     // Red - critical