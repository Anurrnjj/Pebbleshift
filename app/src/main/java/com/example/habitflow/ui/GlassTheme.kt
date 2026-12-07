package com.example.habitflow.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Color & surface tokens inspired by liquid glass over warm orange-red gradients paired with obsidian black.
 */
@Immutable
data class PebblePalette(
    val isDark: Boolean,
    val screenGradient: Brush,
    val modalGradient: Brush,
    val doneGradient: Brush,
    val badgeGradient: Brush,
    val dockBlack: Color,
    val obsidian: Color,
    val pureWhite: Color,
    val ambientGlow: Color,
    val accentOrange: Color,
    val accentRed: Color,
    val accentAmber: Color,
    val glassFill: Brush,
    val glassStrongFill: Brush,
    val glassSmokedFill: Brush,
    val glassBorder: Brush,
    val glassSubtleBorder: Brush,
    val accentRimBorder: Brush,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val scrim: Color
)

private val SignatureOrangeRedPalette = PebblePalette(
    isDark = false,
    screenGradient = Brush.verticalGradient(
        listOf(
            Color(0xFFE6761C),
            Color(0xFFD65117),
            Color(0xFFBC2E17),
            Color(0xFF9C1B16)
        )
    ),
    modalGradient = Brush.verticalGradient(
        listOf(
            Color(0xFF33110B),
            Color(0xFF160A09),
            Color(0xFF09080A)
        )
    ),
    doneGradient = Brush.linearGradient(
        listOf(
            Color(0xFFFF8C3B),
            Color(0xFFE63B19)
        )
    ),
    badgeGradient = Brush.linearGradient(
        listOf(
            Color(0xFFFFA336),
            Color(0xFFE84F1C)
        )
    ),
    dockBlack = Color(0xFF050507),
    obsidian = Color(0xFF0B0B0E),
    pureWhite = Color(0xFFFFFFFF),
    ambientGlow = Color(0xFFFFBD59).copy(alpha = 0.24f),
    accentOrange = Color(0xFFFF8C3B),
    accentRed = Color(0xFFE5391A),
    accentAmber = Color(0xFFFFD166),
    glassFill = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.26f),
            Color.White.copy(alpha = 0.12f)
        )
    ),
    glassStrongFill = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.34f),
            Color.White.copy(alpha = 0.16f)
        )
    ),
    glassSmokedFill = Brush.linearGradient(
        listOf(
            Color(0xFF210C08).copy(alpha = 0.44f),
            Color(0xFF0D0809).copy(alpha = 0.62f)
        )
    ),
    glassBorder = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.56f),
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.32f)
        )
    ),
    glassSubtleBorder = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.38f),
            Color.White.copy(alpha = 0.10f),
            Color.White.copy(alpha = 0.22f)
        )
    ),
    accentRimBorder = Brush.linearGradient(
        listOf(
            Color(0xFFFF9248).copy(alpha = 0.72f),
            Color(0xFFE03319).copy(alpha = 0.35f),
            Color.White.copy(alpha = 0.24f)
        )
    ),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color.White.copy(alpha = 0.82f),
    textMuted = Color.White.copy(alpha = 0.62f),
    scrim = Color.Black.copy(alpha = 0.52f)
)

private val EmberDarkPalette = PebblePalette(
    isDark = true,
    screenGradient = Brush.verticalGradient(
        listOf(
            Color(0xFF6B220F),
            Color(0xFF3E120D),
            Color(0xFF1B0B0B),
            Color(0xFF0D0809)
        )
    ),
    modalGradient = Brush.verticalGradient(
        listOf(
            Color(0xFF260D09),
            Color(0xFF110909),
            Color(0xFF070709)
        )
    ),
    doneGradient = Brush.linearGradient(
        listOf(
            Color(0xFFFF7D2E),
            Color(0xFFD42819)
        )
    ),
    badgeGradient = Brush.linearGradient(
        listOf(
            Color(0xFFFF9233),
            Color(0xFFE03A19)
        )
    ),
    dockBlack = Color(0xFF050507),
    obsidian = Color(0xFF0B0B0E),
    pureWhite = Color(0xFFFFFFFF),
    ambientGlow = Color(0xFFFF6D28).copy(alpha = 0.20f),
    accentOrange = Color(0xFFFF7D2E),
    accentRed = Color(0xFFE6391C),
    accentAmber = Color(0xFFFFCA5C),
    glassFill = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.16f),
            Color.White.copy(alpha = 0.07f)
        )
    ),
    glassStrongFill = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.22f),
            Color.White.copy(alpha = 0.10f)
        )
    ),
    glassSmokedFill = Brush.linearGradient(
        listOf(
            Color(0xFF22110F).copy(alpha = 0.66f),
            Color(0xFF0E090A).copy(alpha = 0.80f)
        )
    ),
    glassBorder = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.38f),
            Color.White.copy(alpha = 0.10f),
            Color.White.copy(alpha = 0.20f)
        )
    ),
    glassSubtleBorder = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.26f),
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = 0.16f)
        )
    ),
    accentRimBorder = Brush.linearGradient(
        listOf(
            Color(0xFFFF8838).copy(alpha = 0.65f),
            Color(0xFFD92B1C).copy(alpha = 0.30f),
            Color.White.copy(alpha = 0.18f)
        )
    ),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color.White.copy(alpha = 0.78f),
    textMuted = Color.White.copy(alpha = 0.56f),
    scrim = Color.Black.copy(alpha = 0.65f)
)

val LocalPebblePalette = staticCompositionLocalOf { SignatureOrangeRedPalette }

object PebbleTheme {
    val palette: PebblePalette
        @Composable get() = LocalPebblePalette.current
}

@Composable
fun PebbleGlassTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) EmberDarkPalette else SignatureOrangeRedPalette
    CompositionLocalProvider(LocalPebblePalette provides palette, content = content)
}
