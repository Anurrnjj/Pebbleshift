package com.example.habitflow.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shared building blocks supporting both Liquid Glass and 2D Hovering Editorial themes. */

/**
 * Multi-layered 2D hovering drop shadow drawn behind cards, pills, and floating circles.
 * Narrowing the deeper layers horizontally creates a tactile lifted/hovering effect over violet and orb surfaces.
 */
fun Modifier.hoverShadow2D(
    enabled: Boolean = true,
    cornerRadius: Dp = 26.dp,
    isCircle: Boolean = false,
    elevation: Dp = 8.dp,
    shadowColor: Color = Color(0xFF08020E)
): Modifier {
    if (!enabled || elevation <= 0.dp) return this
    return drawBehind {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@drawBehind
        val e = elevation.toPx()
        val r = if (isCircle) minOf(w, h) / 2f else minOf(cornerRadius.toPx(), minOf(w, h) / 2f)

        val farInset = minOf(e * 0.62f, w * 0.16f)
        val farY = e * 1.18f
        drawRoundRect(
            color = shadowColor.copy(alpha = 0.20f),
            topLeft = Offset(farInset, farY),
            size = Size((w - farInset * 2f).coerceAtLeast(0f), (h * 0.96f).coerceAtLeast(0f)),
            cornerRadius = CornerRadius(r, r)
        )

        val midInset = minOf(e * 0.30f, w * 0.09f)
        val midY = e * 0.72f
        drawRoundRect(
            color = shadowColor.copy(alpha = 0.34f),
            topLeft = Offset(midInset, midY),
            size = Size((w - midInset * 2f).coerceAtLeast(0f), h),
            cornerRadius = CornerRadius(r, r)
        )

        val nearInset = minOf(e * 0.08f, w * 0.03f)
        val nearY = e * 0.34f
        drawRoundRect(
            color = shadowColor.copy(alpha = 0.50f),
            topLeft = Offset(nearInset, nearY),
            size = Size((w - nearInset * 2f).coerceAtLeast(0f), h),
            cornerRadius = CornerRadius(r, r)
        )

        val contactY = minOf(2.5.dp.toPx(), e * 0.28f)
        drawRoundRect(
            color = shadowColor.copy(alpha = 0.62f),
            topLeft = Offset(0f, contactY),
            size = Size(w, h),
            cornerRadius = CornerRadius(r, r)
        )
    }
}

/**
 * Draws the luminous apricot-to-coral-to-magenta spherical gradient round orb.
 */
fun DrawScope.drawMarsGradientOrb(
    palette: PebblePalette,
    center: Offset,
    radius: Float,
    alpha: Float = 1f
) {
    if (radius <= 0f || alpha <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.45f to palette.orbMid.copy(alpha = 0.24f * alpha),
                0.78f to palette.orbDeep.copy(alpha = 0.10f * alpha),
                1.00f to Color.Transparent
            ),
            center = center,
            radius = radius * 1.30f
        ),
        radius = radius * 1.30f,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to palette.orbHighlight.copy(alpha = alpha),
                0.38f to palette.orbMid.copy(alpha = alpha),
                0.74f to palette.orbDeep.copy(alpha = alpha),
                0.93f to palette.orbFade.copy(alpha = 0.88f * alpha),
                1.00f to palette.orbFade.copy(alpha = 0.45f * alpha)
            ),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.42f),
            radius = radius * 1.38f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                palette.orbHighlight.copy(alpha = 0.44f * alpha),
                Color.Transparent,
                Color.Transparent
            ),
            start = Offset(center.x - radius * 0.75f, center.y - radius),
            end = Offset(center.x + radius * 0.35f, center.y + radius * 0.30f)
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
    )
}

private data class CosmicStar(val x: Float, val y: Float, val radiusDp: Float, val alpha: Float)

private val marsCosmicStars = listOf(
    CosmicStar(0.11f, 0.08f, 1.3f, 0.14f),
    CosmicStar(0.29f, 0.05f, 1.0f, 0.10f),
    CosmicStar(0.46f, 0.13f, 1.5f, 0.16f),
    CosmicStar(0.68f, 0.07f, 1.1f, 0.12f),
    CosmicStar(0.84f, 0.12f, 1.4f, 0.15f),
    CosmicStar(0.92f, 0.22f, 1.0f, 0.09f),
    CosmicStar(0.18f, 0.24f, 1.2f, 0.11f),
    CosmicStar(0.57f, 0.27f, 1.0f, 0.08f),
    CosmicStar(0.76f, 0.33f, 1.4f, 0.13f),
    CosmicStar(0.08f, 0.41f, 1.1f, 0.10f),
    CosmicStar(0.38f, 0.45f, 1.3f, 0.11f),
    CosmicStar(0.89f, 0.48f, 1.2f, 0.12f),
    CosmicStar(0.24f, 0.56f, 1.0f, 0.09f),
    CosmicStar(0.64f, 0.58f, 1.3f, 0.12f)
)

/**
 * Draws the cosmic plum atmosphere, delicate starlight specks, and rising gradient round orb.
 */
fun Modifier.marsCosmicBackdrop(
    palette: PebblePalette,
    orbCenterYFraction: Float = 0.99f,
    orbRadiusFraction: Float = 0.62f,
    orbAlpha: Float = 0.95f
): Modifier {
    if (!palette.isHover2D) {
        return drawBehind {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.ambientGlow, Color.Transparent),
                    center = Offset(size.width * 0.20f, size.height * 0.06f),
                    radius = size.width * 0.90f
                )
            )
        }
    }
    return drawBehind {
        // Subtle violet sky glow at upper left
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF6B328E).copy(alpha = 0.20f), Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.06f),
                radius = size.width * 0.85f
            )
        )
        // Subtle ambient star dust
        marsCosmicStars.forEach { star ->
            drawCircle(
                color = Color(0xFFF3E7FA).copy(alpha = star.alpha),
                radius = star.radiusDp.dp.toPx(),
                center = Offset(size.width * star.x, size.height * star.y)
            )
        }
        // Signature glowing gradient round rising from the lower edge
        drawMarsGradientOrb(
            palette = palette,
            center = Offset(size.width * 0.50f, size.height * orbCenterYFraction),
            radius = size.width * orbRadiusFraction,
            alpha = orbAlpha
        )
        // Gentle vignette blend at the bottom edge so the orb nests cleanly above the dock
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.76f to Color.Transparent,
                    1.00f to palette.dockBlack.copy(alpha = 0.42f)
                )
            )
        )
    }
}

@Composable
fun SectionLabel(text: String, color: Color? = null) {
    val palette = PebbleTheme.palette
    val resolvedColor = color ?: if (palette.isHover2D) palette.eyebrowColor else palette.textSecondary
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = if (palette.isHover2D) 1.8.sp else 1.2.sp,
        color = resolvedColor
    )
}

@Composable
fun ScreenHeading(eyebrow: String, title: String, subtitle: String? = null) {
    val palette = PebbleTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        SectionLabel(
            eyebrow,
            color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber.copy(alpha = 0.92f)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (palette.isHover2D) (-0.8).sp else (-0.6).sp,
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
    shape: Shape = RoundedCornerShape(28.dp),
    smoked: Boolean = true,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    borderBrush: Brush = PebbleTheme.palette.glassBorder,
    hoverCornerRadius: Dp = 26.dp,
    hoverElevation: Dp = if (smoked) 8.dp else 5.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = PebbleTheme.palette
    if (palette.isHover2D) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val dropY by animateDpAsState(
            targetValue = if (onClick != null && enabled && pressed) 2.dp else 0.dp,
            animationSpec = spring(stiffness = Spring.StiffnessHigh),
            label = "hover card press"
        )
        val liveElevation by animateDpAsState(
            targetValue = if (onClick != null && enabled && pressed) 3.dp else hoverElevation,
            animationSpec = spring(stiffness = Spring.StiffnessHigh),
            label = "hover card elevation"
        )
        val surfaceColor = if (smoked) palette.cardSurface else palette.cardSurfaceElevated
        val border = BorderStroke(1.dp, palette.cardBorderColor)
        val inner: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(surfaceColor, shape),
                content = content
            )
        }
        val cardModifier = modifier
            .fillMaxWidth()
            .hoverShadow2D(
                enabled = true,
                cornerRadius = hoverCornerRadius,
                elevation = liveElevation,
                shadowColor = palette.shadowColor
            )
            .graphicsLayer { translationY = dropY.toPx() }
        if (onClick != null) {
            Surface(
                onClick = onClick,
                enabled = enabled,
                interactionSource = interactionSource,
                shape = shape,
                color = Color.Transparent,
                contentColor = palette.textPrimary,
                border = border,
                shadowElevation = 0.dp,
                modifier = cardModifier,
                content = inner
            )
        } else {
            Surface(
                shape = shape,
                color = Color.Transparent,
                contentColor = palette.textPrimary,
                border = border,
                shadowElevation = 0.dp,
                modifier = cardModifier,
                content = inner
            )
        }
        return
    }

    val fill = if (smoked) palette.glassSmokedFill else palette.glassFill
    val border = BorderStroke(1.dp, borderBrush)
    val inner: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(fill, shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.11f), Color.Transparent)
                    ),
                    shape
                ),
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
    if (palette.isHover2D) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val dropY by animateDpAsState(
            targetValue = if (pressed) 1.5.dp else 0.dp,
            animationSpec = spring(stiffness = Spring.StiffnessHigh),
            label = "hover circle press"
        )
        val bgColor = if (solidBlack) palette.hoverWhiteSurface else palette.cardSurfaceElevated
        val tintColor = if (solidBlack) palette.hoverWhiteContent else palette.pureWhite
        Box(modifier = modifier.size(size)) {
            Surface(
                onClick = onClick,
                interactionSource = interactionSource,
                shape = CircleShape,
                color = bgColor,
                contentColor = tintColor,
                border = if (solidBlack) null else BorderStroke(1.dp, palette.cardBorderColor),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .hoverShadow2D(
                        enabled = true,
                        isCircle = true,
                        elevation = if (pressed) 2.dp else if (solidBlack) 8.dp else 5.dp,
                        shadowColor = palette.shadowColor
                    )
                    .graphicsLayer { translationY = dropY.toPx() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = contentDescription, tint = tintColor, modifier = Modifier.size(iconSize))
                }
            }
            if (badgeDot) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(1.dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(palette.cardSurface)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(palette.accentOrange)
                )
            }
        }
        return
    }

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
    val shape = RoundedCornerShape(50)
    if (palette.isHover2D) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val dropY by animateDpAsState(
            targetValue = if (enabled && pressed) 1.5.dp else 0.dp,
            animationSpec = spring(stiffness = Spring.StiffnessHigh),
            label = "hover pill press"
        )
        val bgColor by animateColorAsState(
            targetValue = if (selected) palette.hoverWhiteSurface else palette.cardSurfaceElevated,
            label = "hover pill bg"
        )
        val fgColor by animateColorAsState(
            targetValue = if (selected) palette.hoverWhiteContent else palette.pureWhite,
            label = "hover pill fg"
        )
        val elev by animateDpAsState(
            targetValue = when {
                !enabled -> 0.dp
                pressed -> 2.dp
                selected -> 7.dp
                else -> 4.dp
            },
            animationSpec = spring(stiffness = Spring.StiffnessHigh),
            label = "hover pill shadow"
        )
        Surface(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = shape,
            color = bgColor,
            contentColor = fgColor,
            border = if (selected) null else BorderStroke(1.dp, palette.cardBorderColor),
            shadowElevation = 0.dp,
            modifier = modifier
                .hoverShadow2D(
                    enabled = enabled,
                    cornerRadius = 50.dp,
                    elevation = elev,
                    shadowColor = palette.shadowColor
                )
                .graphicsLayer { translationY = dropY.toPx() }
        ) {
            CompositionLocalProvider(LocalContentColor provides fgColor) {
                Row(
                    modifier = Modifier.padding(contentPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    content = content
                )
            }
        }
        return
    }

    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.obsidian else Color.Transparent,
        label = "glass pill background"
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = bgColor,
        contentColor = palette.pureWhite,
        border = BorderStroke(
            width = 1.dp,
            brush = if (selected) palette.accentRimBorder else palette.glassBorder
        ),
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .then(if (selected) Modifier else Modifier.background(palette.glassFill, shape))
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

/**
 * Stacked deck hero card: translucent glass layers in Glass mode, or 2D hovering matte layers with a nested gradient orb in Mars mode.
 */
@Composable
fun StackedGlassDeck(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 30.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = PebbleTheme.palette
    val mainShape = RoundedCornerShape(cornerRadius)
    if (palette.isHover2D) {
        Box(modifier = modifier.fillMaxWidth()) {
            // Backmost 2D hovering layer
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.80f)
                    .height(26.dp)
                    .hoverShadow2D(enabled = true, cornerRadius = 20.dp, elevation = 4.dp, shadowColor = palette.shadowColor)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(palette.cardSurfaceCalm)
            )
            // Middle 2D hovering layer
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 7.dp)
                    .fillMaxWidth(0.91f)
                    .height(26.dp)
                    .hoverShadow2D(enabled = true, cornerRadius = 24.dp, elevation = 6.dp, shadowColor = palette.shadowColor)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(palette.cardSurfaceElevated)
            )
            // Foreground hero card with subtle nested gradient round
            Surface(
                shape = mainShape,
                color = palette.cardSurface,
                contentColor = palette.textPrimary,
                border = BorderStroke(1.dp, palette.cardBorderColor),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 15.dp)
                    .hoverShadow2D(enabled = true, cornerRadius = cornerRadius, elevation = 10.dp, shadowColor = palette.shadowColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(mainShape)
                        .drawBehind {
                            drawMarsGradientOrb(
                                palette = palette,
                                center = Offset(size.width * 0.88f, size.height * 0.94f),
                                radius = size.width * 0.45f,
                                alpha = 0.28f
                            )
                        }
                        .padding(20.dp),
                    content = content
                )
            }
        }
        return
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // Backmost peek layer
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.78f)
                .height(26.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.24f), Color.Transparent)
                    )
                )
        )
        // Middle peek layer
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 7.dp)
                .fillMaxWidth(0.90f)
                .height(26.dp)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (palette.isDark) 0.22f else 0.36f), Color.Transparent)
                    )
                )
        )
        // Foreground hero card
        Surface(
            shape = mainShape,
            color = Color.Transparent,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, palette.glassBorder),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.glassSmokedFill, mainShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                        ),
                        mainShape
                    )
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
    if (palette.isHover2D) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val dropY by animateDpAsState(
            targetValue = if (enabled && pressed) 2.5.dp else 0.dp,
            animationSpec = spring(stiffness = Spring.StiffnessHigh),
            label = "hover cta press"
        )
        val ctaShape = RoundedCornerShape(18.dp)
        val bgColor = if (enabled) palette.hoverWhiteSurface else palette.cardSurfaceElevated.copy(alpha = 0.72f)
        val fgColor = if (enabled) palette.hoverWhiteContent else palette.textMuted
        Surface(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = ctaShape,
            color = bgColor,
            contentColor = fgColor,
            border = if (enabled) null else BorderStroke(1.dp, palette.cardBorderColor),
            shadowElevation = 0.dp,
            modifier = modifier
                .hoverShadow2D(
                    enabled = enabled,
                    cornerRadius = 18.dp,
                    elevation = if (pressed) 3.dp else 10.dp,
                    shadowColor = palette.shadowColor
                )
                .graphicsLayer { translationY = dropY.toPx() }
        ) {
            CompositionLocalProvider(LocalContentColor provides fgColor) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    content = content
                )
            }
        }
        return
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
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
    LiquidGlassCard(shape = RoundedCornerShape(28.dp), smoked = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (palette.isHover2D) {
                Surface(
                    shape = CircleShape,
                    color = palette.hoverWhiteSurface,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .size(52.dp)
                        .hoverShadow2D(enabled = true, isCircle = true, elevation = 7.dp, shadowColor = palette.shadowColor)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(symbol, color = palette.hoverWhiteContent, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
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
            }
            Spacer(Modifier.height(16.dp))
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
    if (palette.isHover2D) {
        return SwitchDefaults.colors(
            checkedThumbColor = palette.hoverWhiteSurface,
            checkedTrackColor = palette.accentOrange,
            checkedBorderColor = palette.orbHighlight.copy(alpha = 0.80f),
            uncheckedThumbColor = Color(0xFFE6D9F2),
            uncheckedTrackColor = palette.cardSurfaceElevated,
            uncheckedBorderColor = palette.cardBorderColor
        )
    }
    return SwitchDefaults.colors(
        checkedThumbColor = palette.pureWhite,
        checkedTrackColor = palette.obsidian,
        checkedBorderColor = palette.accentOrange.copy(alpha = 0.7f),
        uncheckedThumbColor = palette.pureWhite.copy(alpha = 0.88f),
        uncheckedTrackColor = Color.White.copy(alpha = 0.18f),
        uncheckedBorderColor = Color.White.copy(alpha = 0.34f)
    )
}
