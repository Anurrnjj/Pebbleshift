package com.example.habitflow.ui

import java.util.Locale

const val GLASS_ICON_PREFIX = "icon:"
const val DEFAULT_HABIT_ICON_ID = "eco"
const val DEFAULT_HABIT_ICON_TOKEN = "$GLASS_ICON_PREFIX$DEFAULT_HABIT_ICON_ID"

data class HabitIconEntry(
    val id: String,
    val label: String,
    val category: String,
    val fallbackEmoji: String,
    val keywords: String
)

fun glassIconToken(id: String): String = "$GLASS_ICON_PREFIX$id"

fun isGlassIconToken(raw: String?): Boolean = raw != null && raw.startsWith(GLASS_ICON_PREFIX)

private fun stripVariationSelectors(value: String): String =
    value.trim().replace("\uFE0F", "").replace("\uFE0E", "")

/**
 * Pure Kotlin metadata catalog for PebbleShift's theme-synced Liquid Glass habit icons.
 * Kept separate from Compose [androidx.compose.ui.graphics.vector.ImageVector] references so
 * background notification/widget broadcasts and JVM tests incur zero graphics overhead.
 */
object HabitIconCatalog {
    val categories: List<String> = listOf(
        "Fitness",
        "Health",
        "Food",
        "Mind",
        "Study",
        "Work",
        "Finance",
        "Creative",
        "Home",
        "Social",
        "Nature",
        "Goals"
    )

    val all: List<HabitIconEntry> = listOf(
        // Fitness (18)
        HabitIconEntry("workout", "Workout", "Fitness", "🏋️", "gym lift weights strength dumbbell barbell exercise muscle"),
        HabitIconEntry("run", "Run", "Fitness", "🏃", "jog running sprint cardio marathon shoes track"),
        HabitIconEntry("walk", "Walk", "Fitness", "🚶", "steps stroll walking commute outdoor"),
        HabitIconEntry("bike", "Cycling", "Fitness", "🚴", "bicycle bike spin ride cardio"),
        HabitIconEntry("swim", "Swim", "Fitness", "🏊", "pool swimming laps water cardio"),
        HabitIconEntry("yoga", "Yoga", "Fitness", "🧘", "stretch flexibility pilates posture zen"),
        HabitIconEntry("hike", "Hike", "Fitness", "🥾", "hiking trail trek mountain climb"),
        HabitIconEntry("gymnastics", "Stretch", "Fitness", "🤸", "gymnastics mobility warmup calisthenics core"),
        HabitIconEntry("martial_arts", "Martial Arts", "Fitness", "🥋", "boxing karate kickboxing judo mma spar"),
        HabitIconEntry("soccer", "Soccer", "Fitness", "⚽", "football ball pitch match sport"),
        HabitIconEntry("basketball", "Basketball", "Fitness", "🏀", "hoops court dribble sport"),
        HabitIconEntry("tennis", "Tennis", "Fitness", "🎾", "racket padel badminton squash court"),
        HabitIconEntry("volleyball", "Volleyball", "Fitness", "🏐", "beach net team sport"),
        HabitIconEntry("baseball", "Baseball", "Fitness", "⚾", "bat softball catch sport"),
        HabitIconEntry("cricket", "Cricket", "Fitness", "🏏", "wicket bat pitch sport"),
        HabitIconEntry("golf", "Golf", "Fitness", "⛳", "swing putting course sport"),
        HabitIconEntry("rowing", "Rowing", "Fitness", "🚣", "erg kayak boat pull cardio"),
        HabitIconEntry("skate", "Skate", "Fitness", "🛹", "skateboarding board balance sport"),
        HabitIconEntry("surf", "Surf", "Fitness", "🏄", "surfing ocean waves board"),
        HabitIconEntry("kayak", "Kayak", "Fitness", "🛶", "paddling canoe river water"),
        HabitIconEntry("ski", "Ski", "Fitness", "⛷️", "skiing snow winter slope"),
        HabitIconEntry("football", "Football", "Fitness", "🏈", "rugby gridiron sport"),
        HabitIconEntry("hockey", "Hockey", "Fitness", "🏒", "ice rink stick sport"),
        HabitIconEntry("posture", "Mobility", "Fitness", "🧍", "stand posture ergonomic body stretch"),

        // Health (16)
        HabitIconEntry("water", "Hydrate", "Health", "💧", "drink water glass bottle hydration"),
        HabitIconEntry("drink", "Fluids", "Health", "🥤", "electrolytes smoothie beverage drink"),
        HabitIconEntry("sleep", "Sleep", "Health", "💤", "bedtime rest nap night hours"),
        HabitIconEntry("alarm", "Wake Early", "Health", "⏰", "morning alarm wakeup routine rise"),
        HabitIconEntry("alarm_on", "No Snooze", "Health", "⏱️", "wake on time alarm clock"),
        HabitIconEntry("sunlight", "Sunlight", "Health", "☀️", "morning sun vitamin d outside circadian"),
        HabitIconEntry("medicine", "Supplements", "Health", "💊", "vitamins pills medication dose health"),
        HabitIconEntry("checkup", "Health Care", "Health", "🩺", "doctor clinic checkup first aid medical"),
        HabitIconEntry("heart_rate", "Cardio", "Health", "💓", "pulse monitor heart vitals health"),
        HabitIconEntry("heart", "Self Care", "Health", "❤️", "love care wellbeing heart health"),
        HabitIconEntry("wash_hands", "Hygiene", "Health", "🧼", "wash hands clean soap routine"),
        HabitIconEntry("skincare", "Skincare", "Health", "🧴", "sunscreen spf lotion moisturizer sanitizer face"),
        HabitIconEntry("shower", "Cold Shower", "Health", "🚿", "shower rinse cold refresh morning"),
        HabitIconEntry("bath", "Bath", "Health", "🛁", "soak relax unwind warm tub"),
        HabitIconEntry("smoke_free", "Smoke Free", "Health", "🚭", "quit smoking vape nicotine clean"),
        HabitIconEntry("no_drinks", "Alcohol Free", "Health", "🚱", "sober quit drinking alcohol dry"),
        HabitIconEntry("healing", "Recovery", "Health", "🩹", "heal rehab rest injury physio"),

        // Food (14)
        HabitIconEntry("meal", "Healthy Meal", "Food", "🥗", "eat food salad nutrition diet plate"),
        HabitIconEntry("dining", "Mindful Eat", "Food", "🍽️", "dining slow chew meal utensils"),
        HabitIconEntry("coffee", "Coffee", "Food", "☕", "espresso latte caffeine morning brew limit"),
        HabitIconEntry("cafe", "Cafe Break", "Food", "☕", "cup mug pause warm drink"),
        HabitIconEntry("tea", "Tea", "Food", "🍵", "matcha herbal green tea chamomile"),
        HabitIconEntry("groceries", "Groceries", "Food", "🛒", "market shop produce vegetables fruit"),
        HabitIconEntry("kitchen", "Meal Prep", "Food", "🥦", "fridge prep kitchen cook vegetables"),
        HabitIconEntry("cooking", "Cook Home", "Food", "🍳", "soup recipe homemade dinner pot"),
        HabitIconEntry("breakfast", "Breakfast", "Food", "🥞", "morning meal eggs oats fuel"),
        HabitIconEntry("lunch", "Lunch", "Food", "🥪", "midday meal pack lunchbox"),
        HabitIconEntry("dinner", "Dinner", "Food", "🍲", "evening meal light supper early"),
        HabitIconEntry("bakery", "Bake", "Food", "🥐", "bread pastry bakery snack"),
        HabitIconEntry("no_sugar", "No Sweets", "Food", "🍨", "icecream dessert sugar candy treat cut"),
        HabitIconEntry("no_junk", "No Junk Food", "Food", "🍔", "fastfood burger diet takeout skip"),

        // Mind (15)
        HabitIconEntry("spa", "Calm", "Mind", "🌿", "relax calm peace wellness lotus spa"),
        HabitIconEntry("air", "Breathe", "Mind", "🌬️", "breathwork deep breath exhale calm lungs"),
        HabitIconEntry("mindset", "Mindset", "Mind", "🧠", "brain think therapy mental clarity psychology"),
        HabitIconEntry("gratitude", "Gratitude", "Mind", "😊", "mood happy thankful positive smile"),
        HabitIconEntry("joy", "Joy", "Mind", "😄", "laugh cheer delight upbeat grin"),
        HabitIconEntry("evening", "Wind Down", "Mind", "🌙", "night calm moon bedtime stars routine"),
        HabitIconEntry("sunrise", "Dawn", "Mind", "🌅", "twilight sunrise sunset dusk golden hour"),
        HabitIconEntry("dark_mode", "Night Off", "Mind", "🌑", "dim lights blue light melatonin"),
        HabitIconEntry("light_mode", "Fresh Start", "Mind", "🔆", "bright clarity energy morning light"),
        HabitIconEntry("balance", "Balance", "Mind", "⚖️", "equilibrium harmony stoic steady calm"),
        HabitIconEntry("focus", "Mindful", "Mind", "👁️", "awareness observe present attention notice"),
        HabitIconEntry("eye_rest", "Eye Break", "Mind", "😌", "rest eyes 20-20-20 screen break blink"),
        HabitIconEntry("quiet", "Silence", "Mind", "🔇", "do not disturb quiet stillness solitude"),
        HabitIconEntry("phone_detox", "No Phone", "Mind", "📵", "digital detox no scroll offline screen"),
        HabitIconEntry("kindness", "Kindness", "Mind", "🙏", "charity give compassion help donate gratitude"),

        // Study (16)
        HabitIconEntry("book", "Read", "Study", "📖", "reading book chapter page literature pdf"),
        HabitIconEntry("pages", "Open Book", "Study", "📖", "novel story fiction nonfiction pages"),
        HabitIconEntry("journal", "Journal", "Study", "📓", "notebook diary log write book"),
        HabitIconEntry("bookmark", "Study Notes", "Study", "🔖", "bookmark revise highlight review"),
        HabitIconEntry("library", "Bookshelf", "Study", "📚", "books study library research read"),
        HabitIconEntry("school", "Course", "Study", "🎓", "learn class lecture degree exam university"),
        HabitIconEntry("edit", "Write", "Study", "✏️", "writing draft sentences blog pen pencil"),
        HabitIconEntry("notes", "Take Notes", "Study", "📝", "note memo summary jot capture"),
        HabitIconEntry("essay", "Diary", "Study", "🪶", "calligraphy essay reflection author write"),
        HabitIconEntry("article", "Article", "Study", "📄", "read essay paper blog docs"),
        HabitIconEntry("news", "News", "Study", "📰", "newspaper briefing daily digest read"),
        HabitIconEntry("language", "Language", "Study", "🗣️", "translate vocab duolingo speak Spanish French"),
        HabitIconEntry("science", "Science", "Study", "🔬", "lab experiment biology chemistry physics"),
        HabitIconEntry("math", "Math", "Study", "📐", "calculate algebra logic numbers problems"),
        HabitIconEntry("idea", "Brainstorm", "Study", "💡", "lightbulb insight learn think spark"),
        HabitIconEntry("quiz", "Flashcards", "Study", "❓", "anki quiz recall test trivia study"),

        // Work (18)
        HabitIconEntry("laptop", "Deep Work", "Work", "💻", "computer work remote focus session"),
        HabitIconEntry("desktop", "Desk Session", "Work", "🖥️", "monitor pc workstation office"),
        HabitIconEntry("code", "Code", "Work", "💻", "programming software dev build leetcode"),
        HabitIconEntry("terminal", "Engineering", "Work", "⌨️", "cli shell script linux devops hack"),
        HabitIconEntry("briefcase", "Career", "Work", "💼", "job business office work professional"),
        HabitIconEntry("email", "Inbox Zero", "Work", "📧", "mail reply messages organize email"),
        HabitIconEntry("calendar", "Plan Day", "Work", "📅", "schedule agenda event calendar morning"),
        HabitIconEntry("event_done", "Daily Review", "Work", "📆", "check schedule wrap up evening plan"),
        HabitIconEntry("checklist", "To-Do List", "Work", "✅", "tasks checklist prioritize plan list"),
        HabitIconEntry("task_alt", "Complete", "Work", "☑️", "done finish tick ship execute"),
        HabitIconEntry("schedule", "Time Block", "Work", "🕒", "clock punctual routine hours"),
        HabitIconEntry("timer", "Pomodoro", "Work", "⏲️", "stopwatch sprint timed focus"),
        HabitIconEntry("hourglass", "Patience", "Work", "⏳", "deep wait sustained focus block"),
        HabitIconEntry("speed", "Momentum", "Work", "⚡", "velocity fast efficient output"),
        HabitIconEntry("rocket", "Ship Project", "Work", "🚀", "launch startup side project build"),
        HabitIconEntry("trending", "Growth", "Work", "📈", "improve compound progress analytics"),
        HabitIconEntry("chart", "Metrics", "Work", "📊", "stats track data dashboard review"),
        HabitIconEntry("insights", "Insights", "Work", "✨", "analytics reflect pattern strategy"),

        // Finance (11)
        HabitIconEntry("savings", "Save Money", "Finance", "🐖", "piggy bank emergency fund stash save"),
        HabitIconEntry("dollar", "Budget", "Finance", "💵", "money cash dollars track income"),
        HabitIconEntry("bank", "Invest", "Finance", "🏦", "stocks etf portfolio retirement bank"),
        HabitIconEntry("wallet", "Spending", "Finance", "👛", "wallet cash allowance limit spend"),
        HabitIconEntry("card", "No Spend", "Finance", "💳", "credit debit freeze impulse card"),
        HabitIconEntry("receipt", "Expenses", "Finance", "🧾", "log receipts taxes bookkeeping audit"),
        HabitIconEntry("bills", "Pay Bills", "Finance", "💰", "payments rent invoice clear debt"),
        HabitIconEntry("coin", "Earn", "Finance", "🪙", "wealth revenue side hustle coin"),
        HabitIconEntry("shopping", "Shop Smart", "Finance", "🛍️", "bag mindful buy list"),
        HabitIconEntry("store", "Business", "Finance", "🏪", "storefront sales shop client"),
        HabitIconEntry("diamond", "Net Worth", "Finance", "💎", "gem luxury milestone value asset"),

        // Creative (15)
        HabitIconEntry("palette", "Art", "Creative", "🎨", "paint color draw studio canvas"),
        HabitIconEntry("brush", "Sketch", "Creative", "🖌️", "illustrate watercolor ink brush"),
        HabitIconEntry("draw", "Doodle", "Creative", "✒️", "freehand line art lettering sketch"),
        HabitIconEntry("music", "Music", "Creative", "🎵", "song practice guitar violin play"),
        HabitIconEntry("piano", "Piano", "Creative", "🎹", "keys keyboard synth chords practice"),
        HabitIconEntry("headphones", "Listen", "Creative", "🎧", "audiobook album lo-fi music focus"),
        HabitIconEntry("podcast", "Podcast", "Creative", "🎙️", "episodes audio talk learn show"),
        HabitIconEntry("mic", "Speak", "Creative", "🎤", "sing voice vocal public speaking record"),
        HabitIconEntry("camera", "Photo", "Creative", "📷", "photography picture shoot snap lens"),
        HabitIconEntry("video", "Film", "Creative", "📹", "youtube vlog record video edit"),
        HabitIconEntry("movie", "Cinema", "Creative", "🎬", "film watch classic documentary"),
        HabitIconEntry("theater", "Acting", "Creative", "🎭", "improv drama comedy story perform"),
        HabitIconEntry("design", "Design", "Creative", "📐", "ui ux craft figma prototype"),
        HabitIconEntry("gaming", "Gaming", "Creative", "🎮", "games controller unwind limit play"),
        HabitIconEntry("puzzle", "Puzzle", "Creative", "🧩", "chess sudoku crosswords brain logic"),

        // Home (13)
        HabitIconEntry("home", "Tidy Home", "Home", "🏠", "house apartment reset room neat"),
        HabitIconEntry("bed", "Make Bed", "Home", "🛏️", "sheets bedroom tidy morning pillow"),
        HabitIconEntry("clean", "Clean", "Home", "🧹", "wipe vacuum sweep chores sparkle"),
        HabitIconEntry("laundry", "Laundry", "Home", "🧺", "wash fold clothes basket iron"),
        HabitIconEntry("closet", "Outfit", "Home", "👕", "clothes prep wardrobe lay out checkroom"),
        HabitIconEntry("declutter", "Declutter", "Home", "🗑️", "minimalism toss clear trash donate"),
        HabitIconEntry("garden", "Garden", "Home", "🌻", "yard water plants lawn soil"),
        HabitIconEntry("flowers", "Plants", "Home", "🌸", "florist bloom houseplant mist water"),
        HabitIconEntry("tools", "DIY / Fix", "Home", "🔧", "build repair wrench maintenance"),
        HabitIconEntry("desk", "Clear Desk", "Home", "🪑", "chair workspace tidy reset evening"),
        HabitIconEntry("recycle", "Recycle", "Home", "♻️", "compost zero waste green eco"),
        HabitIconEntry("lock", "Lock Up", "Home", "🔒", "security night check doors safe"),
        HabitIconEntry("umbrella", "Prep Bag", "Home", "☂️", "weather ready coat pack evening"),

        // Social (12)
        HabitIconEntry("people", "Friends", "Social", "👥", "hangout socialize connect mates"),
        HabitIconEntry("person", "Me Time", "Social", "👤", "identity solo reflect check-in"),
        HabitIconEntry("groups", "Community", "Social", "🤝", "club team group meetup circle"),
        HabitIconEntry("call", "Call Family", "Social", "📞", "phone mom dad parents call friend"),
        HabitIconEntry("chat", "Reach Out", "Social", "💬", "text message check in reply dm"),
        HabitIconEntry("forum", "Discuss", "Social", "🗣️", "conversation debate mentor talk"),
        HabitIconEntry("voice", "Practice Talk", "Social", "🗣️", "communication speech assertiveness"),
        HabitIconEntry("handshake", "Network", "Social", "🤝", "partner trust mentor promise"),
        HabitIconEntry("family", "Family Time", "Social", "👨‍👩‍👧", "dinner home loved ones quality"),
        HabitIconEntry("parenting", "Kids", "Social", "🧸", "child playtime read baby story"),
        HabitIconEntry("pets", "Pet Care", "Social", "🐕", "walk dog feed cat animal groom"),
        HabitIconEntry("celebrate", "Celebrate", "Social", "🎉", "party win birthday gratitude joy"),

        // Nature (12)
        HabitIconEntry("eco", "Grow", "Nature", "🌱", "sprout seedling leaf plant habit start"),
        HabitIconEntry("grass", "Ground", "Nature", "🌾", "barefoot lawn grass outside earth"),
        HabitIconEntry("park", "Go Outside", "Nature", "🌳", "trees park fresh air break bench"),
        HabitIconEntry("forest", "Forest Walk", "Nature", "🌲", "woods pine trail nature breath"),
        HabitIconEntry("mountain", "Summit", "Nature", "⛰️", "terrain peak outdoors climb view"),
        HabitIconEntry("beach", "Beach", "Nature", "🏖️", "sand sun coast rest vacation"),
        HabitIconEntry("waves", "Cold Plunge", "Nature", "🌊", "ocean river sea water flow calm"),
        HabitIconEntry("ice", "Ice Bath", "Nature", "❄️", "cold exposure winter snow chill"),
        HabitIconEntry("fire", "Streak Fire", "Nature", "🔥", "flame burn passion discipline heat"),
        HabitIconEntry("flight", "Travel", "Nature", "✈️", "plane trip adventure pack fly"),
        HabitIconEntry("car", "Drive Safe", "Nature", "🚗", "commute car road errand clean"),
        HabitIconEntry("explore", "Explore", "Nature", "🧭", "compass curious discover wander map"),
        HabitIconEntry("world", "Big Picture", "Nature", "🌍", "earth globe planet impact"),

        // Goals (13)
        HabitIconEntry("target", "Target", "Goals", "🎯", "bullseye focus goal aim priority"),
        HabitIconEntry("flag", "Milestone", "Goals", "🚩", "goal finish checkpoint dream"),
        HabitIconEntry("trophy", "Win Day", "Goals", "🏆", "award champion victory compete"),
        HabitIconEntry("medal", "Honor", "Goals", "🏅", "badge achievement rank pride"),
        HabitIconEntry("premium", "Mastery", "Goals", "🎖️", "excellence craft 1 percent ribbon"),
        HabitIconEntry("star", "Top Priority", "Goals", "⭐", "highlight essential star favorite"),
        HabitIconEntry("sparkles", "Shine", "Goals", "✨", "magic glow polish awesome delight"),
        HabitIconEntry("bolt", "Energy", "Goals", "⚡", "spark instant 2-minute rule power"),
        HabitIconEntry("verified", "Keep Promise", "Goals", "✅", "integrity vote identity honest"),
        HabitIconEntry("shield", "Boundaries", "Goals", "🛡️", "say no protect focus discipline"),
        HabitIconEntry("key", "Keystone", "Goals", "🔑", "unlock trigger anchor cue habit"),
        HabitIconEntry("gift", "Reward", "Goals", "🎁", "treat reinforce celebrate milestone"),
        HabitIconEntry("thumb_up", "Stay Positive", "Goals", "👍", "encourage affirm approve good")
    )

    private val byId: Map<String, HabitIconEntry> = all.associateBy { it.id }

    private val searchable: Map<String, String> = all.associate { entry ->
        entry.id to "${entry.label} ${entry.category} ${entry.keywords} ${entry.id}".lowercase(Locale.ROOT)
    }

    /** Maps legacy Unicode emojis (variation selectors stripped) to matching theme-synced glass icons. */
    private val legacyEmojiToId: Map<String, String> = mapOf(
        // Fitness
        "💪" to "workout",
        "🏋" to "workout",
        "🏃" to "run",
        "👟" to "run",
        "🚶" to "walk",
        "🚴" to "bike",
        "🏊" to "swim",
        "🧘" to "yoga",
        "🧘\u200D♀" to "yoga",
        "🧘\u200D♂" to "yoga",
        "⚽" to "soccer",
        "🥾" to "hike",
        "🤸" to "gymnastics",
        "🎾" to "tennis",
        "🏀" to "basketball",
        "🏐" to "volleyball",
        "⚾" to "baseball",
        "🏏" to "cricket",
        "⛳" to "golf",
        "🥋" to "martial_arts",
        "🥊" to "martial_arts",
        "🛹" to "skate",
        "🏄" to "surf",
        // Health
        "💧" to "water",
        "🚰" to "water",
        "🥤" to "drink",
        "💤" to "sleep",
        "😴" to "sleep",
        "🦷" to "wash_hands",
        "🧼" to "wash_hands",
        "🧴" to "skincare",
        "💊" to "medicine",
        "🩺" to "checkup",
        "❤" to "heart",
        "💓" to "heart_rate",
        "☀" to "sunlight",
        "🚿" to "shower",
        "🛁" to "bath",
        "🚭" to "smoke_free",
        // Food
        "🥗" to "meal",
        "🥬" to "meal",
        "🥦" to "kitchen",
        "🍎" to "meal",
        "🥑" to "meal",
        "🍽" to "dining",
        "☕" to "coffee",
        "🍵" to "tea",
        "🍳" to "cooking",
        "🛒" to "groceries",
        "🥞" to "breakfast",
        "🍔" to "no_junk",
        "🍨" to "no_sugar",
        // Mind
        "🌱" to "eco",
        "🌿" to "spa",
        "🕯" to "evening",
        "🌙" to "evening",
        "🌅" to "sunrise",
        "🌸" to "flowers",
        "☮" to "balance",
        "⚖" to "balance",
        "🫁" to "air",
        "🌬" to "air",
        "🙏" to "kindness",
        "🌈" to "sparkles",
        "😊" to "gratitude",
        "📵" to "phone_detox",
        // Study
        "📚" to "library",
        "📖" to "book",
        "📓" to "journal",
        "🔖" to "bookmark",
        "✏" to "edit",
        "🧠" to "mindset",
        "🎓" to "school",
        "📝" to "notes",
        "🔬" to "science",
        "🗣" to "language",
        "📐" to "math",
        "💡" to "idea",
        "📰" to "news",
        // Work
        "💻" to "laptop",
        "🖥" to "desktop",
        "⌨" to "terminal",
        "💼" to "briefcase",
        "📅" to "calendar",
        "📆" to "event_done",
        "🗓" to "calendar",
        "📧" to "email",
        "🎯" to "target",
        "📌" to "flag",
        "📊" to "chart",
        "🗂" to "checklist",
        "✅" to "checklist",
        "⏰" to "alarm",
        "⏱" to "timer",
        "⏳" to "hourglass",
        "🤝" to "handshake",
        "🚀" to "rocket",
        "⚡" to "bolt",
        // Finance
        "💰" to "bills",
        "💵" to "dollar",
        "🪙" to "coin",
        "🏦" to "bank",
        "💳" to "card",
        "📈" to "trending",
        "🧾" to "receipt",
        "🐖" to "savings",
        "💎" to "diamond",
        "🛍" to "shopping",
        // Creative
        "🎨" to "palette",
        "🖌" to "brush",
        "🎸" to "music",
        "🎵" to "music",
        "🎹" to "piano",
        "🎧" to "headphones",
        "🎙" to "podcast",
        "🎤" to "mic",
        "📷" to "camera",
        "📹" to "video",
        "🎬" to "movie",
        "🧶" to "design",
        "🎮" to "gaming",
        "🧩" to "puzzle",
        // Home / Social / Nature / Goals
        "🏠" to "home",
        "🛏" to "bed",
        "🧹" to "clean",
        "🧺" to "laundry",
        "🌻" to "garden",
        "♻" to "recycle",
        "🔒" to "lock",
        "✈" to "flight",
        "🚗" to "car",
        "🐕" to "pets",
        "🐶" to "pets",
        "🐱" to "pets",
        "📞" to "call",
        "💬" to "chat",
        "👥" to "people",
        "🎉" to "celebrate",
        "🌳" to "park",
        "🌲" to "forest",
        "⛰" to "mountain",
        "🏖" to "beach",
        "🌊" to "waves",
        "❄" to "ice",
        "🔥" to "fire",
        "🧭" to "explore",
        "🌍" to "world",
        "🏆" to "trophy",
        "🏅" to "medal",
        "⭐" to "star",
        "🌟" to "sparkles",
        "✨" to "sparkles",
        "🔑" to "key",
        "🛡" to "shield",
        "🎁" to "gift"
    )

    val defaultEntry: HabitIconEntry = byId.getValue(DEFAULT_HABIT_ICON_ID)

    fun findById(id: String): HabitIconEntry? = byId[id]

    /**
     * Resolves either a stored `"icon:<id>"` token or a mapped legacy Unicode emoji to its glass icon ID.
     * Blank strings and unrecognized `"icon:..."` tokens safely return [DEFAULT_HABIT_ICON_ID].
     * Returns null only for unmapped custom Unicode emojis so caller UI can preserve them if needed.
     */
    fun resolveIconId(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return DEFAULT_HABIT_ICON_ID
        if (trimmed.startsWith(GLASS_ICON_PREFIX)) {
            val id = trimmed.removePrefix(GLASS_ICON_PREFIX)
            return if (id in byId) id else DEFAULT_HABIT_ICON_ID
        }
        val normalized = stripVariationSelectors(trimmed)
        return legacyEmojiToId[normalized]
    }

    /** Returns a clean Unicode emoji for plain-text surfaces (notifications, share text, home-screen widgets). */
    fun fallbackEmoji(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return defaultEntry.fallbackEmoji
        val id = resolveIconId(trimmed)
        if (id != null) return byId[id]?.fallbackEmoji ?: defaultEntry.fallbackEmoji
        return if (trimmed.startsWith(GLASS_ICON_PREFIX)) defaultEntry.fallbackEmoji else trimmed
    }

    fun labelFor(raw: String?): String {
        val id = resolveIconId(raw) ?: return "Custom"
        return byId[id]?.label ?: defaultEntry.label
    }

    fun categoryFor(raw: String?): String {
        val id = resolveIconId(raw) ?: return "Custom"
        return byId[id]?.category ?: defaultEntry.category
    }

    fun search(query: String, category: String? = null): List<HabitIconEntry> {
        val pool = if (category.isNullOrBlank() || category == "All") {
            all
        } else {
            all.filter { it.category == category }
        }
        val cleaned = query.trim().lowercase(Locale.ROOT)
        if (cleaned.isEmpty()) return pool
        val tokens = cleaned.split(Regex("\\s+"))
        return pool.filter { entry ->
            val hay = searchable[entry.id].orEmpty()
            tokens.all { token -> hay.contains(token) }
        }
    }
}
