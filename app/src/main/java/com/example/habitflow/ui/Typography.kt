package com.example.habitflow.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.habitflow.R

// Manrope is bundled, so the app does not need a network connection for fonts.
// Android's normal font fallback supplies glyphs outside this font's coverage.
val PebbleFont = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold)
)

private fun pebbleStyle(size: Int, lineHeight: Int, weight: FontWeight, tracking: Float = 0f) = TextStyle(
    fontFamily = PebbleFont, fontWeight = weight, fontSize = size.sp,
    lineHeight = lineHeight.sp, letterSpacing = tracking.sp
)

// A complete Material scale keeps sheets, buttons, tabs, menus and all pages consistent.
val PebbleTypography = Typography(
    displayLarge = pebbleStyle(48, 56, FontWeight.Bold, -1.2f),
    displayMedium = pebbleStyle(40, 48, FontWeight.Bold, -0.9f),
    displaySmall = pebbleStyle(36, 44, FontWeight.Bold, -0.7f),
    headlineLarge = pebbleStyle(32, 40, FontWeight.Bold, -0.6f),
    headlineMedium = pebbleStyle(28, 36, FontWeight.Bold, -0.5f),
    headlineSmall = pebbleStyle(24, 32, FontWeight.SemiBold, -0.3f),
    titleLarge = pebbleStyle(21, 29, FontWeight.SemiBold, -0.2f),
    titleMedium = pebbleStyle(17, 24, FontWeight.SemiBold, 0f),
    titleSmall = pebbleStyle(15, 22, FontWeight.SemiBold, 0f),
    bodyLarge = pebbleStyle(16, 24, FontWeight.Normal, 0f),
    bodyMedium = pebbleStyle(14, 21, FontWeight.Normal, 0f),
    bodySmall = pebbleStyle(13, 19, FontWeight.Normal, 0f),
    labelLarge = pebbleStyle(14, 20, FontWeight.SemiBold, 0.1f),
    labelMedium = pebbleStyle(13, 19, FontWeight.Medium, 0.1f),
    labelSmall = pebbleStyle(12, 17, FontWeight.Medium, 0.1f)
)
