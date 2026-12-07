package com.example.habitflow.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.habitflow.R

// Plus Jakarta Sans is bundled locally in four static weights for offline-first rendering.
// Android's normal font fallback supplies glyphs outside this font's coverage.
val PebbleFont = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold)
)

private fun pebbleStyle(size: Int, lineHeight: Int, weight: FontWeight, tracking: Float = 0f) = TextStyle(
    fontFamily = PebbleFont, fontWeight = weight, fontSize = size.sp,
    lineHeight = lineHeight.sp, letterSpacing = tracking.sp
)

// A complete Material scale keeps sheets, buttons, tabs, menus and all pages consistent.
val PebbleTypography = Typography(
    displayLarge = pebbleStyle(48, 56, FontWeight.Bold, -1.4f),
    displayMedium = pebbleStyle(40, 48, FontWeight.Bold, -1.0f),
    displaySmall = pebbleStyle(34, 42, FontWeight.Bold, -0.8f),
    headlineLarge = pebbleStyle(32, 40, FontWeight.Bold, -0.7f),
    headlineMedium = pebbleStyle(28, 36, FontWeight.Bold, -0.5f),
    headlineSmall = pebbleStyle(24, 32, FontWeight.SemiBold, -0.3f),
    titleLarge = pebbleStyle(20, 28, FontWeight.SemiBold, -0.2f),
    titleMedium = pebbleStyle(17, 23, FontWeight.SemiBold, -0.1f),
    titleSmall = pebbleStyle(15, 21, FontWeight.SemiBold, 0f),
    bodyLarge = pebbleStyle(16, 24, FontWeight.Normal, 0.05f),
    bodyMedium = pebbleStyle(14, 21, FontWeight.Normal, 0.05f),
    bodySmall = pebbleStyle(13, 18, FontWeight.Normal, 0.1f),
    labelLarge = pebbleStyle(14, 20, FontWeight.SemiBold, 0.15f),
    labelMedium = pebbleStyle(13, 18, FontWeight.Medium, 0.15f),
    labelSmall = pebbleStyle(11, 16, FontWeight.Medium, 0.25f)
)
