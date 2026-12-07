package com.example.habitflow.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class PebbleUiStyle {
    LIQUID_GLASS,
    HOVER_2D
}

enum class GlassColorTheme(
    val id: String,
    val label: String,
    val swatchStart: Color,
    val swatchEnd: Color,
    val uiStyle: PebbleUiStyle = PebbleUiStyle.LIQUID_GLASS
) {
    RED("red", "Crimson", Color(0xFFE03131), Color(0xFF7A0B16)),
    ORANGE("orange", "Ember", Color(0xFFE6761C), Color(0xFF9C1B16)),
    BLUE("blue", "Sapphire", Color(0xFF2F81F7), Color(0xFF0B2559)),
    EMERALD("emerald", "Emerald", Color(0xFF10B981), Color(0xFF064E3B)),
    VIOLET("violet", "Amethyst", Color(0xFF8B5CF6), Color(0xFF3B0764)),
    MONO("mono", "Titanium", Color(0xFF4B5563), Color(0xFF111827)),
    MARS("mars", "Mars Violet", Color(0xFFFFA97A), Color(0xFF261233), PebbleUiStyle.HOVER_2D);

    companion object {
        fun fromId(id: String?): GlassColorTheme = entries.firstOrNull { it.id == id } ?: RED
    }
}

/**
 * Color & surface tokens supporting both Liquid Glass and 2D Hovering Editorial themes.
 */
@Immutable
data class PebblePalette(
    val isDark: Boolean,
    val uiStyle: PebbleUiStyle,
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
    val materialPrimaryLight: Color,
    val materialContainerLight: Color,
    val materialContainerDark: Color,
    val glassFill: Brush,
    val glassStrongFill: Brush,
    val glassSmokedFill: Brush,
    val glassBorder: Brush,
    val glassSubtleBorder: Brush,
    val accentRimBorder: Brush,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val scrim: Color,
    // 2D Hovering theme & gradient-round tokens (safe defaults for glass themes)
    val cardSurface: Color,
    val cardSurfaceElevated: Color,
    val cardSurfaceCalm: Color,
    val cardBorderColor: Color,
    val dividerColor: Color,
    val hoverWhiteSurface: Color,
    val hoverWhiteContent: Color,
    val hoverWhiteMuted: Color,
    val shadowColor: Color,
    val eyebrowColor: Color,
    val orbHighlight: Color,
    val orbMid: Color,
    val orbDeep: Color,
    val orbFade: Color
) {
    val isHover2D: Boolean get() = uiStyle == PebbleUiStyle.HOVER_2D
}

private data class ThemeSpec(
    val lightStops: List<Color>,
    val darkStops: List<Color>,
    val modalStops: List<Color>,
    val accentBright: Color,
    val accentDeep: Color,
    val highlight: Color,
    val ambient: Color,
    val smokedTopLight: Color,
    val smokedTopDark: Color,
    val materialPrimaryLight: Color,
    val materialContainerLight: Color,
    val materialContainerDark: Color
)

private fun specFor(theme: GlassColorTheme): ThemeSpec = when (theme) {
    GlassColorTheme.RED -> ThemeSpec(
        lightStops = listOf(Color(0xFFD91E2A), Color(0xFFB3121E), Color(0xFF8C0B16), Color(0xFF63060E)),
        darkStops = listOf(Color(0xFF641117), Color(0xFF3A0B0F), Color(0xFF1A0709), Color(0xFF0B0708)),
        modalStops = listOf(Color(0xFF2D0A0E), Color(0xFF140809), Color(0xFF080709)),
        accentBright = Color(0xFFFF2B3A),
        accentDeep = Color(0xFFB80E1E),
        highlight = Color(0xFFFFD6DA),
        ambient = Color(0xFFFF3644),
        smokedTopLight = Color(0xFF1E080A),
        smokedTopDark = Color(0xFF200C0E),
        materialPrimaryLight = Color(0xFFC41E28),
        materialContainerLight = Color(0xFFFFE2E4),
        materialContainerDark = Color(0xFF4A1217)
    )
    GlassColorTheme.ORANGE -> ThemeSpec(
        lightStops = listOf(Color(0xFFE6761C), Color(0xFFD65117), Color(0xFFBC2E17), Color(0xFF9C1B16)),
        darkStops = listOf(Color(0xFF6B220F), Color(0xFF3E120D), Color(0xFF1B0B0B), Color(0xFF0D0809)),
        modalStops = listOf(Color(0xFF33110B), Color(0xFF160A09), Color(0xFF09080A)),
        accentBright = Color(0xFFFF8C3B),
        accentDeep = Color(0xFFE5391A),
        highlight = Color(0xFFFFD166),
        ambient = Color(0xFFFFBD59),
        smokedTopLight = Color(0xFF210C08),
        smokedTopDark = Color(0xFF22110F),
        materialPrimaryLight = Color(0xFFD64B18),
        materialContainerLight = Color(0xFFFFE5D6),
        materialContainerDark = Color(0xFF47180E)
    )
    GlassColorTheme.BLUE -> ThemeSpec(
        lightStops = listOf(Color(0xFF1F6FEB), Color(0xFF1850B5), Color(0xFF113782), Color(0xFF0A2052)),
        darkStops = listOf(Color(0xFF0E2F66), Color(0xFF0A1D42), Color(0xFF081024), Color(0xFF070910)),
        modalStops = listOf(Color(0xFF0B2147), Color(0xFF081224), Color(0xFF07080D)),
        accentBright = Color(0xFF53A8FF),
        accentDeep = Color(0xFF1D5CE0),
        highlight = Color(0xFF93C5FD),
        ambient = Color(0xFF60A5FA),
        smokedTopLight = Color(0xFF081429),
        smokedTopDark = Color(0xFF0C182E),
        materialPrimaryLight = Color(0xFF1A5CD8),
        materialContainerLight = Color(0xFFDFEAFF),
        materialContainerDark = Color(0xFF0E2958)
    )
    GlassColorTheme.EMERALD -> ThemeSpec(
        lightStops = listOf(Color(0xFF139164), Color(0xFF0D7152), Color(0xFF08523E), Color(0xFF05382B)),
        darkStops = listOf(Color(0xFF0B4D38), Color(0xFF082E23), Color(0xFF061A14), Color(0xFF060C0A)),
        modalStops = listOf(Color(0xFF0A3325), Color(0xFF071A14), Color(0xFF060A09)),
        accentBright = Color(0xFF34D399),
        accentDeep = Color(0xFF059669),
        highlight = Color(0xFFA7F3D0),
        ambient = Color(0xFF6EE7B7),
        smokedTopLight = Color(0xFF061E16),
        smokedTopDark = Color(0xFF0A2119),
        materialPrimaryLight = Color(0xFF0E7A55),
        materialContainerLight = Color(0xFFD8F7EA),
        materialContainerDark = Color(0xFF0B3D2C)
    )
    GlassColorTheme.VIOLET -> ThemeSpec(
        lightStops = listOf(Color(0xFF7C3AED), Color(0xFF6125C9), Color(0xFF47189B), Color(0xFF300E6E)),
        darkStops = listOf(Color(0xFF3D1975), Color(0xFF230E47), Color(0xFF130924), Color(0xFF08070E)),
        modalStops = listOf(Color(0xFF28104D), Color(0xFF140926), Color(0xFF08070C)),
        accentBright = Color(0xFFA78BFA),
        accentDeep = Color(0xFF7C3AED),
        highlight = Color(0xFFDDD6FE),
        ambient = Color(0xFFC4B5FD),
        smokedTopLight = Color(0xFF160829),
        smokedTopDark = Color(0xFF1A0D2E),
        materialPrimaryLight = Color(0xFF6B2EDB),
        materialContainerLight = Color(0xFFEDE5FF),
        materialContainerDark = Color(0xFF2E145C)
    )
    GlassColorTheme.MONO -> ThemeSpec(
        lightStops = listOf(Color(0xFF3A3F4B), Color(0xFF272A33), Color(0xFF181A20), Color(0xFF0E1014)),
        darkStops = listOf(Color(0xFF262930), Color(0xFF181A1F), Color(0xFF0F1014), Color(0xFF08090B)),
        modalStops = listOf(Color(0xFF1D2026), Color(0xFF101216), Color(0xFF07080A)),
        accentBright = Color(0xFFE2E8F0),
        accentDeep = Color(0xFF94A3B8),
        highlight = Color(0xFFF8FAFC),
        ambient = Color(0xFFFFFFFF),
        smokedTopLight = Color(0xFF121418),
        smokedTopDark = Color(0xFF14161B),
        materialPrimaryLight = Color(0xFF334155),
        materialContainerLight = Color(0xFFE9ECF1),
        materialContainerDark = Color(0xFF2B2F38)
    )
    GlassColorTheme.MARS -> ThemeSpec(
        lightStops = listOf(Color(0xFF2B153A), Color(0xFF241132), Color(0xFF1B0C27), Color(0xFF13081D)),
        darkStops = listOf(Color(0xFF21102D), Color(0xFF190C23), Color(0xFF12081A), Color(0xFF0B0511)),
        modalStops = listOf(Color(0xFF2B153B), Color(0xFF1E0E2A), Color(0xFF13081C)),
        accentBright = Color(0xFFF4726E),
        accentDeep = Color(0xFFC23361),
        highlight = Color(0xFFFFB584),
        ambient = Color(0xFFF2666E),
        smokedTopLight = Color(0xFF321A44),
        smokedTopDark = Color(0xFF281438),
        materialPrimaryLight = Color(0xFFD64561),
        materialContainerLight = Color(0xFFFFE5E4),
        materialContainerDark = Color(0xFF471E4B)
    )
}

fun pebblePalette(theme: GlassColorTheme, darkTheme: Boolean): PebblePalette {
    val spec = specFor(theme)
    val isHover = theme.uiStyle == PebbleUiStyle.HOVER_2D
    val cardBase = if (isHover) {
        if (darkTheme) Color(0xFF271436) else Color(0xFF321A44)
    } else {
        Color.Transparent
    }
    val cardElevated = if (isHover) {
        if (darkTheme) Color(0xFF331C46) else Color(0xFF3E2253)
    } else {
        Color.Transparent
    }
    val cardCalm = if (isHover) {
        if (darkTheme) Color(0xFF170B21) else Color(0xFF1C0D28)
    } else {
        Color(0xFF0B0B0E)
    }
    val cardBorder = if (isHover) {
        if (darkTheme) Color(0xFF4C2E63).copy(alpha = 0.72f) else Color(0xFF5A3774).copy(alpha = 0.65f)
    } else {
        Color.Transparent
    }
    val plumInk = Color(0xFF1D0D29)
    val eyebrow = if (isHover) Color(0xFFF3978A) else spec.highlight

    return PebblePalette(
        isDark = darkTheme,
        uiStyle = theme.uiStyle,
        screenGradient = Brush.verticalGradient(if (darkTheme) spec.darkStops else spec.lightStops),
        modalGradient = Brush.verticalGradient(spec.modalStops),
        doneGradient = if (isHover) {
            Brush.linearGradient(listOf(Color(0xFFFFB584), spec.accentBright, spec.accentDeep))
        } else {
            Brush.linearGradient(listOf(spec.accentBright, spec.accentDeep))
        },
        badgeGradient = Brush.linearGradient(listOf(spec.accentBright, spec.accentDeep)),
        dockBlack = if (isHover) {
            if (darkTheme) Color(0xFF0B0411) else Color(0xFF12071B)
        } else {
            Color(0xFF050507)
        },
        obsidian = if (isHover) plumInk else Color(0xFF0B0B0E),
        pureWhite = Color(0xFFFFFFFF),
        ambientGlow = spec.ambient.copy(alpha = if (isHover) 0.16f else if (darkTheme) 0.20f else 0.24f),
        accentOrange = spec.accentBright,
        accentRed = spec.accentDeep,
        accentAmber = spec.highlight,
        materialPrimaryLight = spec.materialPrimaryLight,
        materialContainerLight = spec.materialContainerLight,
        materialContainerDark = spec.materialContainerDark,
        glassFill = if (isHover) {
            Brush.linearGradient(listOf(cardElevated, cardElevated))
        } else {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (darkTheme) 0.16f else 0.24f),
                    Color.White.copy(alpha = if (darkTheme) 0.07f else 0.11f)
                )
            )
        },
        glassStrongFill = if (isHover) {
            Brush.linearGradient(listOf(cardElevated, cardBase))
        } else {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (darkTheme) 0.22f else 0.34f),
                    Color.White.copy(alpha = if (darkTheme) 0.10f else 0.16f)
                )
            )
        },
        glassSmokedFill = if (isHover) {
            Brush.linearGradient(listOf(cardBase, cardBase))
        } else {
            Brush.linearGradient(
                listOf(
                    (if (darkTheme) spec.smokedTopDark else spec.smokedTopLight).copy(alpha = if (darkTheme) 0.66f else 0.44f),
                    Color(0xFF0A0A0D).copy(alpha = if (darkTheme) 0.80f else 0.62f)
                )
            )
        },
        glassBorder = if (isHover) {
            Brush.linearGradient(listOf(cardBorder, cardBorder))
        } else {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (darkTheme) 0.38f else 0.56f),
                    Color.White.copy(alpha = if (darkTheme) 0.10f else 0.14f),
                    Color.White.copy(alpha = if (darkTheme) 0.20f else 0.32f)
                )
            )
        },
        glassSubtleBorder = if (isHover) {
            Brush.linearGradient(listOf(cardBorder.copy(alpha = 0.55f), cardBorder.copy(alpha = 0.55f)))
        } else {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (darkTheme) 0.26f else 0.38f),
                    Color.White.copy(alpha = if (darkTheme) 0.08f else 0.10f),
                    Color.White.copy(alpha = if (darkTheme) 0.16f else 0.22f)
                )
            )
        },
        accentRimBorder = if (isHover) {
            Brush.linearGradient(
                listOf(
                    Color(0xFFFFB584).copy(alpha = 0.62f),
                    spec.accentBright.copy(alpha = 0.45f),
                    spec.accentDeep.copy(alpha = 0.28f)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    spec.accentBright.copy(alpha = if (darkTheme) 0.65f else 0.72f),
                    spec.accentDeep.copy(alpha = if (darkTheme) 0.30f else 0.35f),
                    Color.White.copy(alpha = if (darkTheme) 0.18f else 0.24f)
                )
            )
        },
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = if (isHover) Color(0xFFE2D4EE) else Color.White.copy(alpha = if (darkTheme) 0.78f else 0.82f),
        textMuted = if (isHover) Color(0xFFA890BA) else Color.White.copy(alpha = if (darkTheme) 0.56f else 0.62f),
        scrim = if (isHover) Color(0xFF0B0411).copy(alpha = 0.74f) else Color.Black.copy(alpha = if (darkTheme) 0.65f else 0.52f),
        cardSurface = cardBase,
        cardSurfaceElevated = cardElevated,
        cardSurfaceCalm = cardCalm,
        cardBorderColor = cardBorder,
        dividerColor = if (isHover) Color.White.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.20f),
        hoverWhiteSurface = Color(0xFFFFFFFF),
        hoverWhiteContent = plumInk,
        hoverWhiteMuted = Color(0xFF7B678B),
        shadowColor = Color(0xFF08020E),
        eyebrowColor = eyebrow,
        orbHighlight = Color(0xFFFFB784),
        orbMid = Color(0xFFF3686E),
        orbDeep = Color(0xFFB92E5E),
        orbFade = if (darkTheme) Color(0xFF21102D) else Color(0xFF2B153A)
    )
}

val LocalPebblePalette = staticCompositionLocalOf { pebblePalette(GlassColorTheme.RED, darkTheme = false) }

object PebbleTheme {
    val palette: PebblePalette
        @Composable get() = LocalPebblePalette.current
}

@Composable
fun PebbleGlassTheme(
    colorTheme: GlassColorTheme = GlassColorTheme.RED,
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = pebblePalette(colorTheme, darkTheme)
    CompositionLocalProvider(LocalPebblePalette provides palette, content = content)
}
