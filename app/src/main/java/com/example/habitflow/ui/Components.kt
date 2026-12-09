package com.example.habitflow.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/** Shared Liquid Glass building blocks keep every screen and sheet consistent. */

private val PillShape = RoundedCornerShape(50)
private val DeckBackShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
private val DeckMidShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
private val CardTopSheenBrush = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.11f), Color.Transparent)
)
private val DeckBackPeekDark = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
)
private val DeckBackPeekLight = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
)
private val DeckMidPeekDark = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)
)
private val DeckMidPeekLight = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.36f), Color.Transparent)
)
private val DeckTopSheenBrush = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
)

/** Automatically capitalizes the first character of a habit or task title for consistent presentation. */
internal fun String.capitalizeFirst(): String {
    val trimmed = trim()
    if (trimmed.isEmpty()) return ""
    return trimmed.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
    }
}

@Composable
fun SectionLabel(text: String, color: Color = PebbleTheme.palette.textSecondary) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = color
    )
}

@Composable
fun ScreenHeading(eyebrow: String, title: String, subtitle: String? = null) {
    val palette = PebbleTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        SectionLabel(eyebrow, color = palette.accentAmber.copy(alpha = 0.92f))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            color = palette.textPrimary
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
fun TabTopBar(
    profile: ProfileIdentity,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ProfileAvatar(
            name = profile.name,
            avatar = profile.avatar,
            size = 46.dp,
            onClick = onOpenProfile,
            glassStyle = true
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = trailing
        )
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(30.dp),
    smoked: Boolean = true,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    borderBrush: Brush = PebbleTheme.palette.glassBorder,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = PebbleTheme.palette
    val fill = if (smoked) palette.glassSmokedFill else palette.glassFill
    val border = remember(borderBrush) { BorderStroke(1.dp, borderBrush) }
    val inner: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(fill, shape)
                .background(CardTopSheenBrush, shape),
            content = content
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            color = Color.Transparent,
            contentColor = palette.textPrimary,
            border = border,
            modifier = modifier.fillMaxWidth(),
            content = inner
        )
    } else {
        Surface(
            shape = shape,
            color = Color.Transparent,
            contentColor = palette.textPrimary,
            border = border,
            modifier = modifier.fillMaxWidth(),
            content = inner
        )
    }
}

@Composable
fun LiquidGlassIconCircle(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    solidBlack: Boolean = false,
    badgeDot: Boolean = false
) {
    val palette = PebbleTheme.palette
    Box(modifier = modifier.size(size)) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (solidBlack) palette.obsidian else Color.Transparent,
            contentColor = palette.pureWhite,
            border = BorderStroke(1.dp, if (solidBlack) palette.glassSubtleBorder else palette.glassBorder),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = if (solidBlack) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier.fillMaxSize().background(palette.glassFill, CircleShape)
                },
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = contentDescription, tint = palette.pureWhite, modifier = Modifier.size(iconSize))
            }
        }
        if (badgeDot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(palette.accentAmber)
            )
        }
    }
}

@Composable
fun LiquidGlassPill(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val palette = PebbleTheme.palette
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.obsidian else Color.Transparent,
        label = "glass pill background"
    )
    val borderBrush = if (selected) palette.accentRimBorder else palette.glassBorder
    val border = remember(borderBrush) { BorderStroke(width = 1.dp, brush = borderBrush) }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = PillShape,
        color = bgColor,
        contentColor = palette.pureWhite,
        border = border,
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .then(if (selected) Modifier else Modifier.background(palette.glassFill, PillShape))
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

/**
 * Stacked translucent glass peek cards behind a rounded hero card, inspired by layered glass decks.
 */
@Composable
fun StackedGlassDeck(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 32.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = PebbleTheme.palette
    val mainShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val border = remember(palette.glassBorder) { BorderStroke(1.dp, palette.glassBorder) }
    Box(modifier = modifier.fillMaxWidth()) {
        // Backmost peek layer
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.78f)
                .height(26.dp)
                .clip(DeckBackShape)
                .background(if (palette.isDark) DeckBackPeekDark else DeckBackPeekLight)
        )
        // Middle peek layer
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 7.dp)
                .fillMaxWidth(0.90f)
                .height(26.dp)
                .clip(DeckMidShape)
                .background(if (palette.isDark) DeckMidPeekDark else DeckMidPeekLight)
        )
        // Foreground hero card
        Surface(
            shape = mainShape,
            color = Color.Transparent,
            contentColor = palette.textPrimary,
            border = border,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.glassSmokedFill, mainShape)
                    .background(DeckTopSheenBrush, mainShape)
                    .padding(20.dp),
                content = content
            )
        }
    }
}

@Composable
fun BlackActionPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val palette = PebbleTheme.palette
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = PillShape,
        color = if (enabled) palette.obsidian else palette.obsidian.copy(alpha = 0.45f),
        contentColor = if (enabled) palette.pureWhite else palette.pureWhite.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (enabled) palette.accentRimBorder else palette.glassSubtleBorder),
        shadowElevation = if (enabled) 4.dp else 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

@Composable
fun EmptyState(title: String, description: String, symbol: String = "✦") {
    val palette = PebbleTheme.palette
    LiquidGlassCard(shape = RoundedCornerShape(32.dp), smoked = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = palette.obsidian,
                border = BorderStroke(1.dp, palette.accentRimBorder),
                modifier = Modifier.size(50.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(symbol, color = palette.pureWhite, fontSize = 21.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                color = palette.textPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AccentPanel(content: @Composable ColumnScope.() -> Unit) {
    StackedGlassDeck(content = content)
}

@Composable
fun pebbleSwitchColors(): SwitchColors {
    val palette = PebbleTheme.palette
    return SwitchDefaults.colors(
        checkedThumbColor = palette.pureWhite,
        checkedTrackColor = palette.obsidian,
        checkedBorderColor = palette.accentOrange.copy(alpha = 0.7f),
        uncheckedThumbColor = palette.pureWhite.copy(alpha = 0.88f),
        uncheckedTrackColor = Color.White.copy(alpha = 0.18f),
        uncheckedBorderColor = Color.White.copy(alpha = 0.34f)
    )
}
