package com.example.habitflow.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BreakfastDining
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CleanHands
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DesignServices
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DinnerDining
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.DoNotDisturb
import androidx.compose.material.icons.filled.DownhillSkiing
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EmojiFoodBeverage
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Icecream
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Kayaking
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LunchDining
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NoDrinks
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Recycling
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Rowing
import androidx.compose.material.icons.filled.Sanitizer
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Shower
import androidx.compose.material.icons.filled.Skateboarding
import androidx.compose.material.icons.filled.SmokeFree
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsBaseball
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsFootball
import androidx.compose.material.icons.filled.SportsGolf
import androidx.compose.material.icons.filled.SportsGymnastics
import androidx.compose.material.icons.filled.SportsHockey
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SportsTennis
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Surfing
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Suppress("DEPRECATION")
private val glassIconVectors: Map<String, ImageVector> by lazy {
    mapOf(
        // Fitness
        "workout" to Icons.Filled.FitnessCenter,
        "run" to Icons.Filled.DirectionsRun,
        "walk" to Icons.Filled.DirectionsWalk,
        "bike" to Icons.Filled.DirectionsBike,
        "swim" to Icons.Filled.Pool,
        "yoga" to Icons.Filled.SelfImprovement,
        "hike" to Icons.Filled.Hiking,
        "gymnastics" to Icons.Filled.SportsGymnastics,
        "martial_arts" to Icons.Filled.SportsMartialArts,
        "soccer" to Icons.Filled.SportsSoccer,
        "basketball" to Icons.Filled.SportsBasketball,
        "tennis" to Icons.Filled.SportsTennis,
        "volleyball" to Icons.Filled.SportsVolleyball,
        "baseball" to Icons.Filled.SportsBaseball,
        "cricket" to Icons.Filled.SportsCricket,
        "golf" to Icons.Filled.SportsGolf,
        "rowing" to Icons.Filled.Rowing,
        "skate" to Icons.Filled.Skateboarding,
        "surf" to Icons.Filled.Surfing,
        "kayak" to Icons.Filled.Kayaking,
        "ski" to Icons.Filled.DownhillSkiing,
        "football" to Icons.Filled.SportsFootball,
        "hockey" to Icons.Filled.SportsHockey,
        "posture" to Icons.Filled.AccessibilityNew,

        // Health
        "water" to Icons.Filled.WaterDrop,
        "drink" to Icons.Filled.LocalDrink,
        "sleep" to Icons.Filled.Bedtime,
        "alarm" to Icons.Filled.Alarm,
        "alarm_on" to Icons.Filled.AlarmOn,
        "sunlight" to Icons.Filled.WbSunny,
        "medicine" to Icons.Filled.Medication,
        "checkup" to Icons.Filled.MedicalServices,
        "heart_rate" to Icons.Filled.MonitorHeart,
        "heart" to Icons.Filled.Favorite,
        "wash_hands" to Icons.Filled.CleanHands,
        "skincare" to Icons.Filled.Sanitizer,
        "shower" to Icons.Filled.Shower,
        "bath" to Icons.Filled.Bathtub,
        "smoke_free" to Icons.Filled.SmokeFree,
        "no_drinks" to Icons.Filled.NoDrinks,
        "healing" to Icons.Filled.Healing,

        // Food
        "meal" to Icons.Filled.Restaurant,
        "dining" to Icons.Filled.LocalDining,
        "coffee" to Icons.Filled.Coffee,
        "cafe" to Icons.Filled.LocalCafe,
        "tea" to Icons.Filled.EmojiFoodBeverage,
        "groceries" to Icons.Filled.LocalGroceryStore,
        "kitchen" to Icons.Filled.Kitchen,
        "cooking" to Icons.Filled.SoupKitchen,
        "breakfast" to Icons.Filled.BreakfastDining,
        "lunch" to Icons.Filled.LunchDining,
        "dinner" to Icons.Filled.DinnerDining,
        "bakery" to Icons.Filled.BakeryDining,
        "no_sugar" to Icons.Filled.Icecream,
        "no_junk" to Icons.Filled.Fastfood,

        // Mind
        "spa" to Icons.Filled.Spa,
        "air" to Icons.Filled.Air,
        "mindset" to Icons.Filled.Psychology,
        "gratitude" to Icons.Filled.Mood,
        "joy" to Icons.Filled.SentimentVerySatisfied,
        "evening" to Icons.Filled.NightsStay,
        "sunrise" to Icons.Filled.WbTwilight,
        "dark_mode" to Icons.Filled.DarkMode,
        "light_mode" to Icons.Filled.LightMode,
        "balance" to Icons.Filled.Balance,
        "focus" to Icons.Filled.Visibility,
        "eye_rest" to Icons.Filled.VisibilityOff,
        "quiet" to Icons.Filled.DoNotDisturb,
        "phone_detox" to Icons.Filled.PhoneDisabled,
        "kindness" to Icons.Filled.VolunteerActivism,

        // Study
        "book" to Icons.Filled.MenuBook,
        "pages" to Icons.Filled.AutoStories,
        "journal" to Icons.Filled.Book,
        "bookmark" to Icons.Filled.Bookmark,
        "library" to Icons.Filled.LibraryBooks,
        "school" to Icons.Filled.School,
        "edit" to Icons.Filled.Edit,
        "notes" to Icons.Filled.Create,
        "essay" to Icons.Filled.HistoryEdu,
        "article" to Icons.Filled.Article,
        "news" to Icons.Filled.Newspaper,
        "language" to Icons.Filled.Translate,
        "science" to Icons.Filled.Science,
        "math" to Icons.Filled.Calculate,
        "idea" to Icons.Filled.Lightbulb,
        "quiz" to Icons.Filled.Quiz,

        // Work
        "laptop" to Icons.Filled.Laptop,
        "desktop" to Icons.Filled.Computer,
        "code" to Icons.Filled.Code,
        "terminal" to Icons.Filled.Terminal,
        "briefcase" to Icons.Filled.Work,
        "email" to Icons.Filled.Email,
        "calendar" to Icons.Filled.Event,
        "event_done" to Icons.Filled.EventAvailable,
        "checklist" to Icons.Filled.Checklist,
        "task_alt" to Icons.Filled.TaskAlt,
        "schedule" to Icons.Filled.Schedule,
        "timer" to Icons.Filled.Timer,
        "hourglass" to Icons.Filled.HourglassEmpty,
        "speed" to Icons.Filled.Speed,
        "rocket" to Icons.Filled.RocketLaunch,
        "trending" to Icons.Filled.TrendingUp,
        "chart" to Icons.Filled.BarChart,
        "insights" to Icons.Filled.Insights,

        // Finance
        "savings" to Icons.Filled.Savings,
        "dollar" to Icons.Filled.AttachMoney,
        "bank" to Icons.Filled.AccountBalance,
        "wallet" to Icons.Filled.AccountBalanceWallet,
        "card" to Icons.Filled.CreditCard,
        "receipt" to Icons.Filled.Receipt,
        "bills" to Icons.Filled.Payments,
        "coin" to Icons.Filled.MonetizationOn,
        "shopping" to Icons.Filled.ShoppingBag,
        "store" to Icons.Filled.Storefront,
        "diamond" to Icons.Filled.Diamond,

        // Creative
        "palette" to Icons.Filled.Palette,
        "brush" to Icons.Filled.Brush,
        "draw" to Icons.Filled.Draw,
        "music" to Icons.Filled.MusicNote,
        "piano" to Icons.Filled.Piano,
        "headphones" to Icons.Filled.Headphones,
        "podcast" to Icons.Filled.Podcasts,
        "mic" to Icons.Filled.Mic,
        "camera" to Icons.Filled.CameraAlt,
        "video" to Icons.Filled.Videocam,
        "movie" to Icons.Filled.Movie,
        "theater" to Icons.Filled.TheaterComedy,
        "design" to Icons.Filled.DesignServices,
        "gaming" to Icons.Filled.SportsEsports,
        "puzzle" to Icons.Filled.Extension,

        // Home
        "home" to Icons.Filled.Home,
        "bed" to Icons.Filled.Bed,
        "clean" to Icons.Filled.CleaningServices,
        "laundry" to Icons.Filled.LocalLaundryService,
        "closet" to Icons.Filled.Checkroom,
        "declutter" to Icons.Filled.DeleteOutline,
        "garden" to Icons.Filled.Yard,
        "flowers" to Icons.Filled.LocalFlorist,
        "tools" to Icons.Filled.Build,
        "desk" to Icons.Filled.Chair,
        "recycle" to Icons.Filled.Recycling,
        "lock" to Icons.Filled.Lock,
        "umbrella" to Icons.Filled.Umbrella,

        // Social
        "people" to Icons.Filled.People,
        "person" to Icons.Filled.Person,
        "groups" to Icons.Filled.Groups,
        "call" to Icons.Filled.Call,
        "chat" to Icons.Filled.Chat,
        "forum" to Icons.Filled.Forum,
        "voice" to Icons.Filled.RecordVoiceOver,
        "handshake" to Icons.Filled.Handshake,
        "family" to Icons.Filled.FamilyRestroom,
        "parenting" to Icons.Filled.ChildCare,
        "pets" to Icons.Filled.Pets,
        "celebrate" to Icons.Filled.Celebration,

        // Nature
        "eco" to Icons.Filled.Eco,
        "grass" to Icons.Filled.Grass,
        "park" to Icons.Filled.Park,
        "forest" to Icons.Filled.Forest,
        "mountain" to Icons.Filled.Terrain,
        "beach" to Icons.Filled.BeachAccess,
        "waves" to Icons.Filled.Waves,
        "ice" to Icons.Filled.AcUnit,
        "fire" to Icons.Filled.LocalFireDepartment,
        "flight" to Icons.Filled.Flight,
        "car" to Icons.Filled.DirectionsCar,
        "explore" to Icons.Filled.Explore,
        "world" to Icons.Filled.Public,

        // Goals
        "target" to Icons.Filled.TrackChanges,
        "flag" to Icons.Filled.Flag,
        "trophy" to Icons.Filled.EmojiEvents,
        "medal" to Icons.Filled.MilitaryTech,
        "premium" to Icons.Filled.WorkspacePremium,
        "star" to Icons.Filled.Star,
        "sparkles" to Icons.Filled.AutoAwesome,
        "bolt" to Icons.Filled.Bolt,
        "verified" to Icons.Filled.Verified,
        "shield" to Icons.Filled.Shield,
        "key" to Icons.Filled.Key,
        "gift" to Icons.Filled.CardGiftcard,
        "thumb_up" to Icons.Filled.ThumbUp
    )
}

private val pickerCategories: List<String> = listOf("All") + HabitIconCatalog.categories
private val topGlassSheenDark = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent))
private val topGlassSheenLight = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.Transparent))

fun resolveHabitIconVector(raw: String?): ImageVector? {
    val id = HabitIconCatalog.resolveIconId(raw) ?: return null
    return glassIconVectors[id] ?: glassIconVectors.getValue(DEFAULT_HABIT_ICON_ID)
}

/**
 * Circular Liquid Glass icon badge matching the top-right action buttons on HabitsScreen,
 * automatically harmonizing with the active PebbleShift color theme and light/dark appearance.
 */
@Composable
fun GlassHabitIconCircle(
    iconValue: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    highlighted: Boolean = false,
    accentIconTint: Boolean = false,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null
) {
    val palette = PebbleTheme.palette
    val vector = remember(iconValue) { resolveHabitIconVector(iconValue) }
    val activeGlow = remember(palette.accentOrange) {
        Brush.verticalGradient(listOf(palette.accentOrange.copy(alpha = 0.30f), Color.Transparent))
    }
    val sheen = if (palette.isDark) topGlassSheenDark else topGlassSheenLight
    val borderBrush = if (highlighted) palette.accentRimBorder else palette.glassBorder
    val borderWidth = if (highlighted) 1.25.dp else 1.dp
    val tint = if (accentIconTint) palette.accentAmber else palette.pureWhite

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(
                if (highlighted) {
                    Modifier
                        .background(palette.obsidian, CircleShape)
                        .background(activeGlow, CircleShape)
                } else {
                    Modifier
                        .background(palette.glassFill, CircleShape)
                        .background(sheen, CircleShape)
                }
            )
            .border(borderWidth, borderBrush, CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        role = Role.Button,
                        onClickLabel = contentDescription,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (vector != null) {
            Icon(
                imageVector = vector,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        } else {
            Text(
                text = iconValue.trim().ifEmpty { HabitIconCatalog.defaultEntry.fallbackEmoji },
                fontSize = (iconSize.value * 0.92f).sp
            )
        }
    }
}

/** Compact monochrome glass-theme vector glyph for inline habit chips, rows, and popups. */
@Composable
fun GlassHabitGlyph(
    iconValue: String,
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
    tint: Color = PebbleTheme.palette.pureWhite,
    contentDescription: String? = null
) {
    val vector = remember(iconValue) { resolveHabitIconVector(iconValue) }
    if (vector != null) {
        Icon(
            imageVector = vector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier.size(size)
        )
    } else {
        Text(
            text = iconValue.trim().ifEmpty { HabitIconCatalog.defaultEntry.fallbackEmoji },
            fontSize = (size.value * 0.9f).sp,
            modifier = modifier
        )
    }
}

/** Searchable, categorized grid of theme-synced Liquid Glass habit icons. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassHabitIconPicker(
    selectedValue: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PebbleTheme.palette
    val resolvedSelectedId = remember(selectedValue) { HabitIconCatalog.resolveIconId(selectedValue) }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(searchQuery, selectedCategory) {
        HabitIconCatalog.search(searchQuery, selectedCategory)
    }
    val totalCount = HabitIconCatalog.all.size
    val activeLabel = remember(selectedValue) { HabitIconCatalog.labelFor(selectedValue) }
    val activeCategory = remember(selectedValue) { HabitIconCatalog.categoryFor(selectedValue) }

    val searchColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.pureWhite,
        unfocusedTextColor = palette.pureWhite,
        focusedContainerColor = Color.White.copy(alpha = 0.08f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
        focusedBorderColor = palette.accentOrange,
        unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
        focusedPlaceholderColor = palette.textMuted,
        unfocusedPlaceholderColor = palette.textMuted,
        cursorColor = palette.accentOrange
    )

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        smoked = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassHabitIconCircle(
                    iconValue = selectedValue,
                    size = 38.dp,
                    iconSize = 18.dp,
                    highlighted = true,
                    accentIconTint = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeCategory,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        maxLines = 1
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, palette.glassSubtleBorder)
                ) {
                    Text(
                        text = if (filtered.size == totalCount) "$totalCount icons" else "${filtered.size} / $totalCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(40) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search icons (gym, read, water…)") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = palette.accentAmber,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = searchColors
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(pickerCategories, key = { it }) { category ->
                    LiquidGlassPill(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selectedCategory == category) FontWeight.Bold else FontWeight.Medium,
                            color = palette.pureWhite,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching icons. Try another keyword.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 264.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        filtered.forEach { entry ->
                            val isSelected = entry.id == resolvedSelectedId
                            GlassHabitIconCircle(
                                iconValue = glassIconToken(entry.id),
                                size = 44.dp,
                                iconSize = 20.dp,
                                highlighted = isSelected,
                                accentIconTint = isSelected,
                                contentDescription = entry.label,
                                onClick = { onSelect(glassIconToken(entry.id)) }
                            )
                        }
                    }
                }
            }
        }
    }
}
