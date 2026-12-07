package com.example.habitflow.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Placeholder categories for upcoming Atomic Habits quotes, tips, steps, and reminders. */
enum class MindsetCategory(val label: String) {
    QUOTES("Famous Quotes"),
    TIPS("Tips & Tricks"),
    STEPS("4 Laws & Steps"),
    REMINDERS("Mindset Reminders")
}

data class MindsetItem(
    val category: MindsetCategory,
    val title: String,
    val body: String,
    val source: String = "Atomic Habits"
)

private data class MindsetPreview(
    val category: MindsetCategory,
    val icon: ImageVector,
    val description: String
)

private val upcomingMindsetSections = listOf(
    MindsetPreview(
        category = MindsetCategory.QUOTES,
        icon = Icons.Default.FormatQuote,
        description = "Memorable quotes from Atomic Habits and habit science to keep you grounded on tough days."
    ),
    MindsetPreview(
        category = MindsetCategory.TIPS,
        icon = Icons.Default.Lightbulb,
        description = "Practical tricks like habit stacking, environment design, temptation bundling, and the 2-minute rule."
    ),
    MindsetPreview(
        category = MindsetCategory.STEPS,
        icon = Icons.Default.Checklist,
        description = "Clear step-by-step playbooks for the 4 Laws: Obvious, Attractive, Easy, and Satisfying."
    ),
    MindsetPreview(
        category = MindsetCategory.REMINDERS,
        icon = Icons.Default.Notifications,
        description = "Quick daily mindset cues like the 1% better rule, identity votes, and never missing twice."
    )
)

@Composable
fun MindsetScreen(onOpenProfile: () -> Unit = {}) {
    val palette = PebbleTheme.palette
    val profile = rememberProfileIdentity()
    val pulseTransition = rememberInfiniteTransition(label = "mindset sparkle")
    val sparkleScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle scale"
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "mindset-title", contentType = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TabTopBar(profile = profile, onOpenProfile = onOpenProfile)
                ScreenHeading(
                    eyebrow = "Atomic Habits",
                    title = "Mindset",
                    subtitle = "Quotes, insights, and mental reminders for lasting habits."
                )
            }
        }

        item(key = "mindset-coming-soon", contentType = "hero") {
            Box(Modifier.animateItem()) {
                AccentPanel {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (palette.isHover2D) palette.hoverWhiteSurface else palette.obsidian,
                            border = if (palette.isHover2D) null else BorderStroke(1.dp, palette.accentRimBorder),
                            modifier = Modifier.hoverShadow2D(
                                enabled = palette.isHover2D,
                                cornerRadius = 50.dp,
                                elevation = 5.dp,
                                shadowColor = palette.shadowColor
                            )
                        ) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (palette.isHover2D) palette.accentRed else palette.accentAmber,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .graphicsLayer { scaleX = sparkleScale; scaleY = sparkleScale }
                                )
                                Text(
                                    "COMING SOON",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = if (palette.isHover2D) 0.9.sp else 0.1.sp,
                                    color = if (palette.isHover2D) palette.hoverWhiteContent else palette.pureWhite
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Your habit mindset library is on the way",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Soon this space will feature curated Atomic Habits quotes, practical tips & tricks, step-by-step laws, and daily mindset reminders.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        }

        item(key = "mindset-upcoming-heading", contentType = "heading") {
            Column(Modifier.padding(top = 4.dp).animateItem(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionLabel("What's planned", color = if (palette.isHover2D) palette.eyebrowColor else palette.accentAmber)
                Text(
                    "Inside Mindset",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
        }

        items(upcomingMindsetSections, key = { it.category.name }, contentType = { "preview" }) { section ->
            LiquidGlassCard(modifier = Modifier.animateItem(), shape = RoundedCornerShape(24.dp), smoked = true) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (palette.isHover2D) palette.cardSurfaceCalm else palette.obsidian,
                        border = if (palette.isHover2D) BorderStroke(1.dp, palette.cardBorderColor) else BorderStroke(1.dp, palette.accentRimBorder),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                section.icon,
                                contentDescription = null,
                                tint = palette.accentOrange,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                section.category.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (palette.isHover2D) palette.cardSurfaceElevated else Color.White.copy(alpha = 0.16f),
                                border = if (palette.isHover2D) BorderStroke(1.dp, palette.cardBorderColor) else BorderStroke(1.dp, palette.glassSubtleBorder)
                            ) {
                                Text(
                                    if (palette.isHover2D) "SOON" else "Soon",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = if (palette.isHover2D) 0.9.sp else 0.1.sp,
                                    color = palette.pureWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            section.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }

        item(key = "mindset-footer", contentType = "empty") {
            Box(Modifier.animateItem()) {
                EmptyState(
                    title = "Data & daily feed coming soon",
                    description = "Quotes, tips, tricks, and actionable steps will appear here once added.",
                    symbol = "✦"
                )
            }
        }
    }
}
