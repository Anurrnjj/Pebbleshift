package com.example.habitflow.mindset

private fun atomicReflections(): List<ReflectionExercise> = listOf(
    ReflectionExercise(
        id = "re_01",
        title = "Habits Scorecard (Awareness Audit)",
        purpose = "Bring unconscious daily autopilot routines into clear view before changing them.",
        instructions = listOf(
            "List your daily behaviors chronologically from waking up onward.",
            "Tag each + (helpful long-term), - (harmful), or = (neutral).",
            "Spot your top triggers worth reshaping next."
        ),
        completionCondition = "Log at least 6 behaviors with +, -, or = ratings and note your top insight.",
        category = "Awareness",
        estimatedMinutes = 10,
        tags = listOf("scorecard", "awareness", "obvious"),
        source = MindsetSources.atomicHabits("Ch 4"),
        interactiveMode = ReflectionInteractiveMode.SCORECARD_BUILDER,
        fields = listOf(
            ReflectionFieldSpec("top_insight", "Key pattern or next fix", "Which + habits help and which - habits drain you?", isMultiline = true)
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_02",
        title = "Bad Habit Trigger Analysis",
        purpose = "Pinpoint the exact cue behind an unwanted habit so you can make it invisible.",
        instructions = listOf(
            "Pick ONE stubborn unwanted habit (late snacking, endless scrolling, snoozing).",
            "Record the exact location, clock time, people around, preceding emotion, and trigger object.",
            "Design one immediate way to hide that trigger tomorrow."
        ),
        completionCondition = "Fill in all cue fields and one concrete invisibility move.",
        category = "Law 1 · Inversion",
        estimatedMinutes = 8,
        tags = listOf("cues", "invisible", "self-control"),
        source = MindsetSources.atomicHabits("Ch 7"),
        fields = listOf(
            ReflectionFieldSpec("habit_name", "Unwanted habit", "e.g. Late-night phone scrolling"),
            ReflectionFieldSpec("when_where", "Where, when & who is around?", "e.g. 10:30 PM in bed, alone"),
            ReflectionFieldSpec("emotion_cue", "Mood & trigger object", "e.g. Bored/tired + phone beside pillow"),
            ReflectionFieldSpec("obviousness", "How visible is this cue?", isSlider = true, sliderMinLabel = "Hidden (1)", sliderMaxLabel = "Right there (5)"),
            ReflectionFieldSpec("invisibility_fix", "How to hide it tomorrow", "e.g. Charge phone in the kitchen", isMultiline = true)
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_03",
        title = "Create an Implementation Intention",
        purpose = "Convert vague motivation into an automatic time-and-place trigger.",
        instructions = listOf(
            "Use the research-backed formula: 'I will [BEHAVIOR] at [TIME] in [LOCATION].'",
            "Keep timing and location ultra-specific so there is zero guesswork.",
            "Export directly into a PebbleShift habit when ready."
        ),
        completionCondition = "Complete all three parts and rate your confidence.",
        category = "Law 1 · Obvious",
        estimatedMinutes = 5,
        tags = listOf("implementation intention", "cue", "obvious"),
        source = MindsetSources.atomicHabits("Ch 5"),
        interactiveMode = ReflectionInteractiveMode.INTENTION_BUILDER,
        fields = listOf(
            ReflectionFieldSpec("behavior", "I will...", "e.g. read 2 pages"),
            ReflectionFieldSpec("time", "At what exact time?", "e.g. 7:30 AM"),
            ReflectionFieldSpec("location", "In what exact location?", "e.g. the kitchen"),
            ReflectionFieldSpec("confidence", "How realistic does this feel?", isSlider = true, sliderMinLabel = "Low (1)", sliderMaxLabel = "Sure (5)")
        ),
        supportsHabitExport = true
    ),
    ReflectionExercise(
        id = "re_04",
        title = "Build a Habit Stack",
        purpose = "Anchor a brand-new tiny habit straight onto an already automatic routine.",
        instructions = listOf(
            "Choose a daily habit you already never skip (brushing teeth, pouring coffee, closing laptop).",
            "Pair a tiny <30-second or 2-minute new habit immediately afterward.",
            "Tap “Create Habit from This Reflection” below to save your stack right into PebbleShift."
        ),
        completionCondition = "Define your stack and export or test it today.",
        category = "Law 1 · Obvious",
        estimatedMinutes = 8,
        tags = listOf("habit stacking", "cue", "easy"),
        source = MindsetSources.atomicHabits("Ch 5"),
        interactiveMode = ReflectionInteractiveMode.HABIT_STACK_BUILDER,
        fields = listOf(
            ReflectionFieldSpec("current", "After I...", "e.g. pour my morning coffee"),
            ReflectionFieldSpec("new_habit", "I will...", "e.g. write 1 gratitude line"),
            ReflectionFieldSpec("backup_stack", "Optional evening stack", "e.g. After dinner dishes, lay out workout clothes", isMultiline = true)
        ),
        supportsHabitExport = true
    ),
    ReflectionExercise(
        id = "re_05",
        title = "Redesign Your Environment (Room Audit)",
        purpose = "Turn your kitchen, desk, and bedroom into silent allies for good habits.",
        instructions = listOf(
            "Walk into your desk, kitchen, and bedroom with fresh eyes.",
            "Pick one visible cue to place prominently in each space.",
            "Pick one tempting distraction cue to hide or remove."
        ),
        completionCondition = "Log room upgrades for at least two spaces and act on one today.",
        category = "Law 1 · Obvious",
        estimatedMinutes = 15,
        tags = listOf("environment", "design", "sacred space"),
        source = MindsetSources.atomicHabits("Ch 6-7"),
        fields = listOf(
            ReflectionFieldSpec("desk_change", "Desk upgrade", "e.g. Water bottle front and center; phone across room", isMultiline = true),
            ReflectionFieldSpec("kitchen_change", "Kitchen upgrade", "e.g. Fruit bowl at eye level; snacks in high cabinet", isMultiline = true),
            ReflectionFieldSpec("bedroom_change", "Bedroom / phone upgrade", "e.g. Paperback on pillow; charger outside bedroom", isMultiline = true)
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_06",
        title = "Two-Minute Gateway Shrinker",
        purpose = "Defeat procrastination by shrinking any intimidating habit under 2 minutes—with a live timer.",
        instructions = listOf(
            "Enter the big habit you have been avoiding.",
            "Shrink it to a genuine <2-minute gateway step ('open notes', 'lace running shoes').",
            "Run the built-in 2-minute timer right here—or turn it directly into a PebbleShift habit."
        ),
        completionCondition = "Define your 2-minute gateway and run the timer once.",
        category = "Law 3 · Easy",
        estimatedMinutes = 5,
        tags = listOf("two-minute rule", "gateway", "easy"),
        source = MindsetSources.atomicHabits("Ch 13"),
        interactiveMode = ReflectionInteractiveMode.TWO_MIN_SHRINKER,
        fields = listOf(
            ReflectionFieldSpec("big_habit", "Big habit you're delaying", "e.g. Write 1,000 words or run 5 km"),
            ReflectionFieldSpec("gateway", "Under-2-minute starter step", "e.g. Write 1 sentence / lace up shoes"),
            ReflectionFieldSpec("after_note", "How did starting feel?", "Often momentum kicks in once you begin...", isMultiline = true)
        ),
        supportsHabitExport = true
    ),
    ReflectionExercise(
        id = "re_07",
        title = "Identity Statement Builder",
        purpose = "Shift from outcome chasing to voting daily for who you want to become.",
        instructions = listOf(
            "Complete the core identity statement: 'I am a [type of person].'",
            "List 3 tiny weekly proofs ('votes') that demonstrate it.",
            "Save it straight to your PebbleShift Identity Motto or attach it to a new habit."
        ),
        completionCondition = "Write your identity statement and at least 1 proof vote.",
        category = "Identity",
        estimatedMinutes = 8,
        tags = listOf("identity", "votes", "mindset"),
        source = MindsetSources.atomicHabits("Ch 2"),
        interactiveMode = ReflectionInteractiveMode.IDENTITY_BUILDER,
        fields = listOf(
            ReflectionFieldSpec("identity", "I am...", "e.g. a calm, consistent reader"),
            ReflectionFieldSpec("proofs", "3 tiny proofs this week", "1. Read 1 page nightly\n2. Carry book in bag\n3. Share 1 takeaway", isMultiline = true),
            ReflectionFieldSpec("old_story", "Old story you're letting go", "e.g. I'm terrible at sticking with routines")
        ),
        supportsHabitExport = true,
        supportsIdentityMottoExport = true
    ),
    ReflectionExercise(
        id = "re_08",
        title = "Weekly Habit Consistency Review",
        purpose = "Counteract mindless automation drift through intentional reflection.",
        instructions = listOf(
            "Check your PebbleShift streaks and completion trend for the past 7 days.",
            "Celebrate what flowed smoothly, spot one subtle sloppy habit, and choose one tweak.",
            "Keep reviews calm, curious, and guilt-free."
        ),
        completionCondition = "Rate your consistency and write one practical adjustment for next week.",
        category = "Weekly Review",
        estimatedMinutes = 10,
        tags = listOf("review", "reflection", "mastery"),
        source = MindsetSources.atomicHabits("Ch 16 & 20"),
        fields = listOf(
            ReflectionFieldSpec("wins", "Smooth habits this week", "List 2–3 routines that felt automatic...", isMultiline = true),
            ReflectionFieldSpec("drift", "Where quality drifted", "e.g. Skipped warm-up / rushed wind-down", isMultiline = true),
            ReflectionFieldSpec("consistency_score", "Weekly consistency feel", isSlider = true, sliderMinLabel = "Rocky (1)", sliderMaxLabel = "Solid (5)"),
            ReflectionFieldSpec("tweak", "One 1% fix for next week", "e.g. Move yoga mat near bed", isMultiline = true)
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_09",
        title = "Temptation Bundle Designer",
        purpose = "Make necessary routines genuinely attractive by pairing them with favorite treats.",
        instructions = listOf(
            "Name a habit you NEED to do regularly.",
            "Pick an enjoyable activity you genuinely WANT.",
            "Write an only-while rule: 'I will ONLY enjoy [want] while [need].'"
        ),
        completionCondition = "Define one clear only-while bundle (and export it to To-Do to try today).",
        category = "Law 2 · Attractive",
        estimatedMinutes = 8,
        tags = listOf("temptation bundling", "attractive", "motivation"),
        source = MindsetSources.atomicHabits("Ch 8"),
        fields = listOf(
            ReflectionFieldSpec("need_task", "Habit I NEED to do", "e.g. 25-min brisk walk / folding laundry"),
            ReflectionFieldSpec("want_treat", "Treat I WANT to enjoy", "e.g. Favorite audiobook or mystery podcast"),
            ReflectionFieldSpec("bundle_rule", "Strict bundle rule", "e.g. Audio only plays while walking outside", isMultiline = true)
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_10",
        title = "Friction Step Audit",
        purpose = "Measure and shrink starting effort for good habits while adding steps before bad ones.",
        instructions = listOf(
            "Count exact steps required to perform one good habit (aim for ≤ 3 steps).",
            "Count steps to indulge in one unwanted habit (push toward 5+ steps).",
            "Plan one concrete physical friction change tonight."
        ),
        completionCondition = "Log step counts and one friction edit.",
        category = "Law 3 · Easy",
        estimatedMinutes = 10,
        tags = listOf("friction", "least effort", "easy"),
        source = MindsetSources.atomicHabits("Ch 12"),
        interactiveMode = ReflectionInteractiveMode.FRICTION_AUDIT,
        fields = listOf(
            ReflectionFieldSpec("good_habit", "Good habit to ease", "e.g. Morning run"),
            ReflectionFieldSpec("good_steps", "Steps to start (aim ≤ 3)", isSlider = true, sliderMinLabel = "1 step", sliderMaxLabel = "5+ steps"),
            ReflectionFieldSpec("bad_habit", "Unwanted habit to slow down", "e.g. Late-night snacking / scrolling"),
            ReflectionFieldSpec("bad_steps", "Steps to indulge (aim 5+)", isSlider = true, sliderMinLabel = "1 step", sliderMaxLabel = "5+ steps"),
            ReflectionFieldSpec("friction_fix", "Tonight's friction fix", "e.g. Shoes by bed; unplug TV after dinner", isMultiline = true)
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_11",
        title = "Commitment Device Builder",
        purpose = "Set a one-time upfront lock (a “Ulysses contract”) that limits future temptation before your willpower drops.",
        instructions = listOf(
            "Identify your highest-temptation window tomorrow.",
            "Choose a lock: website blocker, smaller dinnerware, alarm across the room, prepaid session.",
            "Commit to activating it today."
        ),
        completionCondition = "Specify your temptation scenario and active lock.",
        category = "Law 3 · Inversion",
        estimatedMinutes = 10,
        tags = listOf("commitment device", "discipline", "automation"),
        source = MindsetSources.atomicHabits("Ch 14"),
        fields = listOf(
            ReflectionFieldSpec("temptation", "Temptation window", "e.g. Checking feeds during 9 AM work"),
            ReflectionFieldSpec("device_type", "Lock type", "e.g. App blocker 8–11 AM + phone in bag"),
            ReflectionFieldSpec("activation", "Exact setup action today", "e.g. Configure focus mode right now", isMultiline = true)
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_12",
        title = "Habit Contract Generator",
        purpose = "Add immediate social and tangible stakes with a trusted accountability witness.",
        instructions = listOf(
            "Name your clear habit schedule, trusted witness, and fair immediate consequence.",
            "Keep the penalty realistic yet annoying enough that you don't brush it off.",
            "Send a message to your witness once drafted."
        ),
        completionCondition = "Complete habit, witness, and penalty fields.",
        category = "Law 4 · Satisfying",
        estimatedMinutes = 10,
        tags = listOf("contract", "accountability", "satisfying"),
        source = MindsetSources.atomicHabits("Ch 17"),
        fields = listOf(
            ReflectionFieldSpec("contract_habit", "Habit & frequency", "e.g. Work out 4x this week before 8 AM"),
            ReflectionFieldSpec("witness", "Accountability witness", "e.g. Sam (sibling / workout buddy)"),
            ReflectionFieldSpec("penalty", "Immediate consequence if missed", "e.g. Treat Sam to coffee or do the dishes")
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_13",
        title = "Plateau Patience Map",
        purpose = "Stay grounded during the Valley of Disappointment—the early flat gap where effort stores up like heat warming an ice cube toward 0°C (32°F)—by naming hidden gains.",
        instructions = listOf(
            "Rate where a stubborn habit currently sits—from early flat effort (1) to visible breakthrough (5).",
            "Write 3 invisible gains already accumulated (better mood, discipline, slight stamina).",
            "Pick a calm date 14 days ahead before re-evaluating."
        ),
        completionCondition = "Mark curve stage and list 3 invisible banked wins.",
        category = "Patience",
        estimatedMinutes = 7,
        tags = listOf("plateau", "patience", "persistence"),
        source = MindsetSources.atomicHabits("Ch 1"),
        fields = listOf(
            ReflectionFieldSpec("habit_focus", "Habit currently feeling slow", "e.g. Learning Spanish / fitness"),
            ReflectionFieldSpec("valley_stage", "Current progress stage", isSlider = true, sliderMinLabel = "Early flat (1)", sliderMaxLabel = "Breakthrough (5)"),
            ReflectionFieldSpec("stored_wins", "3 invisible wins banked so far", "1. ...\n2. ...\n3. ...", isMultiline = true)
        )
    ),
    ReflectionExercise(
        id = "re_14",
        title = "Goldilocks Zone Tuner",
        purpose = "Dial challenge into the ~4–5% sweet spot where motivation and flow peak.",
        instructions = listOf(
            "Rate your target habit's current difficulty from 1 (too easy/bored) to 5 (too hard/anxious) — 3 is the sweet spot.",
            "Nudge up 4–5% if boring, or scale down if overwhelming.",
            "Define immediate feedback that shows progress."
        ),
        completionCondition = "Rate difficulty and write your tuned adjustment.",
        category = "Habit Tuning",
        estimatedMinutes = 5,
        tags = listOf("goldilocks", "flow", "growth"),
        source = MindsetSources.atomicHabits("Ch 19"),
        interactiveMode = ReflectionInteractiveMode.RATING_SLIDERS,
        fields = listOf(
            ReflectionFieldSpec("habit_name", "Habit to calibrate", "e.g. Daily push-ups or Spanish study"),
            ReflectionFieldSpec("difficulty_feel", "Current challenge level", isSlider = true, sliderMinLabel = "Boring (1)", sliderMaxLabel = "Overwhelming (5)"),
            ReflectionFieldSpec("tune_plan", "Next tweak & feedback", "e.g. Add 2 reps or read short dual-language articles", isMultiline = true)
        )
    ),
    ReflectionExercise(
        id = "re_15",
        title = "Tribe & Social Audit",
        purpose = "Spot how your social circles quietly steer habits—and add an uplifting tribe.",
        instructions = listOf(
            "Note 3–5 people you spend the most hours with and what habits they normalize.",
            "Identify one supportive community where your target habit is ordinary.",
            "Schedule one concrete outreach action."
        ),
        completionCondition = "Assess close influences and identify one tribe to connect with.",
        category = "Law 2 · Attractive",
        estimatedMinutes = 12,
        tags = listOf("tribe", "social", "attractive"),
        source = MindsetSources.atomicHabits("Ch 9"),
        fields = listOf(
            ReflectionFieldSpec("close_norms", "Habits of your close circle", "Helpful norms & draining norms...", isMultiline = true),
            ReflectionFieldSpec("target_tribe", "Supportive group to join", "e.g. Local Saturday run club / reading circle"),
            ReflectionFieldSpec("outreach", "First small outreach step", "e.g. RSVP to Saturday group walk")
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_16",
        title = "Decisive Moments Mapper",
        purpose = "Pre-script defaults at daily forks that steer the hours afterward.",
        instructions = listOf(
            "Trace tomorrow's key transitions: Morning wake, Afternoon / finishing work, Post-dinner.",
            "Write a clean 'When [moment], I will [good default]' rule for each.",
            "Keep defaults realistic and immediate."
        ),
        completionCondition = "Script all three daily transition defaults.",
        category = "Law 3 · Easy",
        estimatedMinutes = 10,
        tags = listOf("decisive moments", "systems", "easy"),
        source = MindsetSources.atomicHabits("Ch 13"),
        fields = listOf(
            ReflectionFieldSpec("fork_morning", "Morning fork default", "e.g. Feet hit floor → drink water, not phone"),
            ReflectionFieldSpec("fork_afternoon", "Post-work / afternoon fork", "e.g. Close laptop → lace walking shoes"),
            ReflectionFieldSpec("fork_evening", "Post-dinner fork", "e.g. Finish dinner → brush teeth & put book out")
        )
    ),
    ReflectionExercise(
        id = "re_17",
        title = "Mindset Reframe Lab",
        purpose = "Transform resentment into motivation by rewriting 'I have to' into 'I get to.'",
        instructions = listOf(
            "Write down a habit or obligation currently feeling heavy ('I have to...').",
            "Rate your current resistance 1-5.",
            "Rewrite it as 'I get to [task] because [meaningful benefit]' and re-rate resistance."
        ),
        completionCondition = "Complete the reframe and observe the shift in resistance.",
        category = "Law 2 · Attractive",
        estimatedMinutes = 7,
        tags = listOf("reframing", "mindset", "motivation"),
        source = MindsetSources.atomicHabits("Ch 10"),
        interactiveMode = ReflectionInteractiveMode.REFRAME_LAB,
        fields = listOf(
            ReflectionFieldSpec("have_to", "I have to...", "e.g. wake up early to work out"),
            ReflectionFieldSpec("before_res", "Resistance BEFORE reframing", isSlider = true, sliderMinLabel = "Easy (1)", sliderMaxLabel = "Heavy (5)"),
            ReflectionFieldSpec("get_to", "I get to... because...", "e.g. move my body and feel energetic all day", isMultiline = true),
            ReflectionFieldSpec("after_res", "Resistance AFTER reframing", isSlider = true, sliderMinLabel = "Easy (1)", sliderMaxLabel = "Heavy (5)")
        )
    ),
    ReflectionExercise(
        id = "re_18",
        title = "Quarterly Identity Review",
        purpose = "Step back regularly like James Clear's Annual Reviews to ensure systems serve who you want to be.",
        instructions = listOf(
            "Look back at the past quarter: which identity did your actual habits vote for?",
            "Note gently where habits drifted away from your values.",
            "Choose one identity focus and one core system to strengthen next quarter."
        ),
        completionCondition = "Fill in all four quarterly reflection prompts.",
        category = "Identity Review",
        estimatedMinutes = 15,
        tags = listOf("review", "identity", "conclusion"),
        source = MindsetSources.atomicHabits("Ch 20 & Conclusion"),
        fields = listOf(
            ReflectionFieldSpec("proved_identity", "Identity my habits proved", "e.g. Reliable learner, caring friend...", isMultiline = true),
            ReflectionFieldSpec("drift_area", "Where habits drifted", "e.g. Late bedtime crept back in", isMultiline = true),
            ReflectionFieldSpec("next_identity", "Next quarter identity focus", "I am becoming..."),
            ReflectionFieldSpec("key_system", "Core system to strengthen", "e.g. 10:30 PM phone-docking wind-down", isMultiline = true)
        ),
        supportsIdentityMottoExport = true
    )
)

private fun companionReflections(): List<ReflectionExercise> = listOf(
    ReflectionExercise(
        id = "re_duh_01",
        title = "Habit Loop Craving Lab",
        purpose = "Discover the true craving hidden inside a routine using Duhigg's experimental loop test.",
        instructions = listOf(
            "Pick one unwanted routine (afternoon cookie, social check).",
            "Keep the same cue, yet try 2-3 different substitute routines delivering different rewards (chat, stretch, coffee).",
            "Log which substitute genuinely satisfied the urge."
        ),
        completionCondition = "Map the loop and test at least one substitute routine.",
        category = "The Power of Habit",
        estimatedMinutes = 15,
        tags = listOf("habit loop", "craving", "duhigg"),
        source = MindsetSources.classic("The Power of Habit", "Charles Duhigg", "Ch 3"),
        fields = listOf(
            ReflectionFieldSpec("cue", "Trigger cue (time, place, mood)", "e.g. 3:30 PM boredom at desk"),
            ReflectionFieldSpec("old_routine", "Current unwanted routine", "e.g. Grabbing pastry / opening feeds"),
            ReflectionFieldSpec("experiments", "Substitutes tested & true reward", "e.g. 5-min walk + water satisfied the mental break", isMultiline = true)
        )
    ),
    ReflectionExercise(
        id = "re_duh_02",
        title = "Keystone Habit Finder",
        purpose = "Find the one central habit whose ripples elevate sleep, nutrition, and focus automatically.",
        instructions = listOf(
            "List your top candidate habits.",
            "Rate how strongly your top candidate ripples positively onto your other habits.",
            "Pick ONE keystone to guard for the next 30 days."
        ),
        completionCondition = "Select your #1 keystone habit.",
        category = "The Power of Habit",
        estimatedMinutes = 10,
        tags = listOf("keystone", "systems", "duhigg"),
        source = MindsetSources.classic("The Power of Habit", "Charles Duhigg", "Ch 4"),
        fields = listOf(
            ReflectionFieldSpec("candidates", "Candidate keystone habits", "e.g. Morning walk, 10 PM wind-down, making bed", isMultiline = true),
            ReflectionFieldSpec("impact", "Cascade impact of top choice", isSlider = true, sliderMinLabel = "Low (1)", sliderMaxLabel = "Huge (5)"),
            ReflectionFieldSpec("keystone_choice", "My 30-day keystone commitment", "e.g. 20-min outdoor morning walk")
        ),
        supportsHabitExport = true
    ),
    ReflectionExercise(
        id = "re_dweck_01",
        title = "Growth Mindset Trigger Audit",
        purpose = "Spot fixed-mindset whispers early and switch into curious problem-solving.",
        instructions = listOf(
            "Notice recent moments you avoided challenge, quit early, felt stung by feedback, or envied peers.",
            "Write what the fixed voice claimed.",
            "Rewrite a calm growth response focused on strategy."
        ),
        completionCondition = "Reframe at least 1–2 fixed-mindset triggers.",
        category = "Mindset",
        estimatedMinutes = 10,
        tags = listOf("growth", "not yet", "dweck"),
        source = MindsetSources.classic("Mindset", "Carol Dweck", "Ch 1-8"),
        fields = listOf(
            ReflectionFieldSpec("fixed_voice", "Fixed-mindset trigger & claim", "e.g. Felt stuck and thought “I'm bad at this”", isMultiline = true),
            ReflectionFieldSpec("growth_reframe", "Growth reframe (“Not yet”)", "e.g. “I haven't cracked this yet—I'll ask for feedback and drill it.”", isMultiline = true)
        )
    ),
    ReflectionExercise(
        id = "re_dweck_02",
        title = "Process Praise Audit",
        purpose = "Shift self-talk and encouragement from static traits to effort and strategy.",
        instructions = listOf(
            "List 2-3 recent comments to yourself or others praising or blaming fixed traits.",
            "Rewrite each to recognize effort, strategy tweaks, or persistence."
        ),
        completionCondition = "Rewrite 2 trait-focused remarks into process language.",
        category = "Mindset",
        estimatedMinutes = 7,
        tags = listOf("process", "growth", "dweck"),
        source = MindsetSources.classic("Mindset", "Carol Dweck", "Ch 7"),
        fields = listOf(
            ReflectionFieldSpec("old_praise", "Trait-based comments", "e.g. 'I'm smart' / 'I'm bad at math'", isMultiline = true),
            ReflectionFieldSpec("new_praise", "Process-focused rewrites", "e.g. 'I tested three study strategies until it clicked'", isMultiline = true)
        )
    ),
    ReflectionExercise(
        id = "re_new_01",
        title = "Deep Work Ritual Designer",
        purpose = "Turn deep focus into a smooth, distraction-free daily routine.",
        instructions = listOf(
            "Pick a repeatable daily slot (same time each day works best for most schedules).",
            "Lock in exact location, duration, phone/tab rules, and coffee/desk support.",
            "Track deep hours honestly."
        ),
        completionCondition = "Complete your full Deep Work ritual blueprint.",
        category = "Deep Work",
        estimatedMinutes = 12,
        tags = listOf("deep work", "focus", "newport"),
        source = MindsetSources.classic("Deep Work", "Cal Newport", "Rule 1"),
        fields = listOf(
            ReflectionFieldSpec("location_time", "Where & when you focus deeply", "e.g. Study desk 8:00-9:30 AM"),
            ReflectionFieldSpec("rules", "Strict focus rules", "e.g. Phone in bag, email closed, single doc"),
            ReflectionFieldSpec("shutdown", "Shutdown / metric check", "e.g. Log 90 deep minutes completed")
        ),
        supportsHabitExport = true
    ),
    ReflectionExercise(
        id = "re_new_02",
        title = "Shallow Drain & Tool Audit",
        purpose = "Cut low-value apps using Cal Newport's craftsman rule: keep a tool only if its core benefits far outweigh its downsides.",
        instructions = listOf(
            "List the apps, feeds, and shallow chores eating fragments of your day.",
            "Ask if each brings genuine vital value—not just minor convenience.",
            "Drop or restrict one high-drain tool for a 14-day test."
        ),
        completionCondition = "Name one distracting tool or shallow loop to restrict for 14 days.",
        category = "Deep Work",
        estimatedMinutes = 10,
        tags = listOf("focus", "shallow work", "newport"),
        source = MindsetSources.classic("Deep Work", "Cal Newport", "Rules 3-4"),
        fields = listOf(
            ReflectionFieldSpec("drains", "Biggest shallow attention drains", "e.g. News scrolling / frequent chat checks", isMultiline = true),
            ReflectionFieldSpec("cut_plan", "14-day tool rule or deletion", "e.g. Check messages only at 11 AM & 4 PM", isMultiline = true)
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_covey_01",
        title = "Personal Mission Canvas",
        purpose = "Begin with the end in mind so daily habits reflect your deepest values.",
        instructions = listOf(
            "Picture friends reflecting honestly on your character years ahead.",
            "Distill 3 core values you want your daily choices to express.",
            "Draft a crisp 1-2 sentence mission and export it as your Identity Motto if you wish."
        ),
        completionCondition = "Write your 3 core values and a 1–2 sentence mission statement.",
        category = "The 7 Habits",
        estimatedMinutes = 15,
        tags = listOf("mission", "identity", "covey"),
        source = MindsetSources.classic("The 7 Habits of Highly Effective People", "Stephen R. Covey", "Habit 2"),
        fields = listOf(
            ReflectionFieldSpec("values", "3 core values", "e.g. Integrity, curiosity, warmth"),
            ReflectionFieldSpec("identity", "Personal mission statement", "e.g. A thoughtful builder who protects health and shows up reliably.", isMultiline = true)
        ),
        supportsIdentityMottoExport = true
    ),
    ReflectionExercise(
        id = "re_covey_02",
        title = "Quadrant II Weekly Planner",
        purpose = "Schedule important non-urgent growth habits before daily crises take over.",
        instructions = listOf(
            "Separate urgent crises (Quadrant I) and urgent low-value noise (Quadrant III) from important, non-urgent investments (Quadrant II).",
            "List 2–3 high-leverage Quadrant II blocks (fitness, learning, deep work, relationships).",
            "Lock them on this week's calendar first."
        ),
        completionCondition = "Define two concrete Quadrant II blocks.",
        category = "The 7 Habits",
        estimatedMinutes = 12,
        tags = listOf("quadrant ii", "planning", "covey"),
        source = MindsetSources.classic("The 7 Habits of Highly Effective People", "Stephen R. Covey", "Habit 3"),
        fields = listOf(
            ReflectionFieldSpec("q3_noise", "Quadrant III noise to cut", "e.g. Unplanned meetings / instant pings", isMultiline = true),
            ReflectionFieldSpec("q2_blocks", "2 Quadrant II priorities", "1. ...\n2. ...", isMultiline = true)
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_duck_01",
        title = "Grit Passion & Perseverance Check",
        purpose = "Gauge your sustained interest and perseverance around your north-star goal.",
        instructions = listOf(
            "Name your long-term goal.",
            "Rate your sustained interest and perseverance through setbacks 1-5.",
            "Pick one deliberate practice step to reinforce the weaker pillar."
        ),
        completionCondition = "Rate both pillars and name one deliberate stretch.",
        category = "Grit",
        estimatedMinutes = 8,
        tags = listOf("grit", "perseverance", "duckworth"),
        source = MindsetSources.classic("Grit", "Angela Duckworth", "Ch 4-8"),
        interactiveMode = ReflectionInteractiveMode.RATING_SLIDERS,
        fields = listOf(
            ReflectionFieldSpec("north_star", "Long-term north star goal", "e.g. Run a half-marathon / ship an app"),
            ReflectionFieldSpec("passion_score", "Sustained passion consistency", isSlider = true, sliderMinLabel = "Shifting (1)", sliderMaxLabel = "Steady (5)"),
            ReflectionFieldSpec("perseverance_score", "Stick-to-it perseverance after setbacks", isSlider = true, sliderMinLabel = "Fragile (1)", sliderMaxLabel = "Gritty (5)"),
            ReflectionFieldSpec("next_practice", "Next deliberate practice focus", "e.g. 20-min tempo drill twice a week", isMultiline = true)
        )
    ),
    ReflectionExercise(
        id = "re_duck_02",
        title = "Interest Deep Dive",
        purpose = "Cultivate genuine curiosity before expecting heroic discipline.",
        instructions = listOf(
            "List 2-3 subjects you naturally stay curious about even without deadlines.",
            "Design a fun 1-2 hour hands-on experiment for the brightest spark this week."
        ),
        completionCondition = "Name your curiosity spark and schedule a small exploration.",
        category = "Grit",
        estimatedMinutes = 10,
        tags = listOf("interest", "grit", "duckworth"),
        source = MindsetSources.classic("Grit", "Angela Duckworth", "Ch 6"),
        fields = listOf(
            ReflectionFieldSpec("sparks", "Topics that spark natural curiosity", "e.g. Sound design, urban sketching, botany", isMultiline = true),
            ReflectionFieldSpec("experiment", "This week's hands-on trial", "e.g. Sketch 3 café cups Saturday morning")
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_kahn_01",
        title = "Slow-Thinking Bias & Plan Check",
        purpose = "Catch fast intuitive traps—WYSIATI (“What You See Is All There Is”) and the planning fallacy (underestimating time)—using slow, analytical thinking.",
        instructions = listOf(
            "Pick one upcoming plan or recent snap reaction from fast intuition (System 1).",
            "Check base rates: how long did similar tasks actually take last month?",
            "Pause with slow thinking (System 2) and add a realistic buffer."
        ),
        completionCondition = "Write one snap assumption and its factual reality check.",
        category = "Thinking, Fast and Slow",
        estimatedMinutes = 7,
        tags = listOf("biases", "decisions", "kahneman"),
        source = MindsetSources.classic("Thinking, Fast and Slow", "Daniel Kahneman", "Parts 1-3"),
        fields = listOf(
            ReflectionFieldSpec("snap_call", "Quick gut assumption (System 1)", "e.g. Thought I could finish in 1 hour"),
            ReflectionFieldSpec("slow_check", "Past-average check (System 2)", "e.g. Past tasks took 2.5 hours; blocked 3 hours", isMultiline = true)
        )
    ),
    ReflectionExercise(
        id = "re_ess_01",
        title = "Essentialist Elimination Audit",
        purpose = "Clear out trivial tasks so your vital few habits shine.",
        instructions = listOf(
            "List active commitments, side projects, and weekly drains.",
            "Select only the vital few worth full energy.",
            "Draft a gracious one-line 'no' to release one non-essential item."
        ),
        completionCondition = "Identify vital few priorities and one polite 'no' script.",
        category = "Essentialism",
        estimatedMinutes = 12,
        tags = listOf("essentialism", "priorities", "mckeown"),
        source = MindsetSources.classic("Essentialism", "Greg McKeown", "Part 3"),
        fields = listOf(
            ReflectionFieldSpec("vital_few", "Top 3 truly essential priorities", "1. ...\n2. ...\n3. ...", isMultiline = true),
            ReflectionFieldSpec("no_script", "Polite 'no' script for one non-essential", "e.g. 'I'm focusing deeply on core projects right now so I must decline.'", isMultiline = true)
        )
    ),
    ReflectionExercise(
        id = "re_hou_01",
        title = "Money Behavior & Margin Audit",
        purpose = "Build calm, sustainable saving habits shaped around your real life.",
        instructions = listOf(
            "Reflect briefly on how your upbringing shaped comfort vs. anxiety around money.",
            "Design a reasonable automated saving buffer that still leaves joy today."
        ),
        completionCondition = "Write one personal insight and one reasonable safety buffer.",
        category = "The Psychology of Money",
        estimatedMinutes = 10,
        tags = listOf("compounding", "margin", "housel"),
        source = MindsetSources.classic("The Psychology of Money", "Morgan Housel", "No One's Crazy & Save"),
        fields = listOf(
            ReflectionFieldSpec("money_story", "One belief shaped by your background", "e.g. Security matters more to me than luxury", isMultiline = true),
            ReflectionFieldSpec("reasonable_plan", "Reasonable automated saving habit", "e.g. Auto-save 10% every payday with zero guilt", isMultiline = true)
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_fra_01",
        title = "Meaning Triad Finder",
        purpose = "Uncover deep personal meaning through work, love, or courageous attitude.",
        instructions = listOf(
            "Pick one challenging area or draining obligation.",
            "Ask what meaningful purpose it serves across craft, loving connection, or inner courage.",
            "Distill a crisp 'why' anchor."
        ),
        completionCondition = "Save your personal 'why' anchor sentence.",
        category = "Man's Search for Meaning",
        estimatedMinutes = 10,
        tags = listOf("meaning", "purpose", "frankl"),
        source = MindsetSources.classic("Man's Search for Meaning", "Viktor Frankl", "Parts 1-2"),
        fields = listOf(
            ReflectionFieldSpec("challenge", "Hardship or tough routine", "e.g. Early morning rehab exercises"),
            ReflectionFieldSpec("why_anchor", "My 'why' sentence", "e.g. So I can hike pain-free with family this summer", isMultiline = true)
        )
    ),
    ReflectionExercise(
        id = "re_gog_01",
        title = "Accountability Mirror & Cookie Jar",
        purpose = "Pair clear self-honesty with proven evidence from your past wins.",
        instructions = listOf(
            "Name one excuse you've been using honestly without cruelty.",
            "Fill your Cookie Jar with 3 hard obstacles you already survived.",
            "Pick one small daily discomfort to build mental toughness safely."
        ),
        completionCondition = "Log honest mirror truth, 3 victories, and one micro-discomfort.",
        category = "Can't Hurt Me",
        estimatedMinutes = 6,
        tags = listOf("accountability", "cookie jar", "goggins"),
        source = MindsetSources.classic("Can't Hurt Me", "David Goggins", "Mirror & Cookie Jar"),
        fields = listOf(
            ReflectionFieldSpec("mirror_truth", "One excuse I am done telling myself", "e.g. Waiting for perfect weather or mood"),
            ReflectionFieldSpec("cookie_jar", "3 wins in my Cookie Jar", "1. ...\n2. ...\n3. ...", isMultiline = true),
            ReflectionFieldSpec("callous", "One healthy daily discomfort", "e.g. Cold rinse finish or stairs instead of elevator")
        )
    ),
    ReflectionExercise(
        id = "re_pink_01",
        title = "Autonomy · Mastery · Purpose Check",
        purpose = "Upgrade stale habits using intrinsic motivation (Daniel Pink's Motivation 3.0): choice, progress, and purpose.",
        instructions = listOf(
            "Score one habit 1-5 on Autonomy (choice), Mastery (growth), and Purpose (meaning).",
            "Adjust the lowest-scoring dimension today."
        ),
        completionCondition = "Rate all three sliders and name one improvement.",
        category = "Drive",
        estimatedMinutes = 8,
        tags = listOf("autonomy", "mastery", "pink"),
        source = MindsetSources.classic("Drive", "Daniel H. Pink", "Parts 2-3"),
        interactiveMode = ReflectionInteractiveMode.RATING_SLIDERS,
        fields = listOf(
            ReflectionFieldSpec("habit_name", "Habit to energize", "e.g. Evening study or strength routine"),
            ReflectionFieldSpec("autonomy", "Autonomy (control over when/how)", isSlider = true, sliderMinLabel = "Forced (1)", sliderMaxLabel = "Chosen (5)"),
            ReflectionFieldSpec("mastery", "Mastery (feeling progress)", isSlider = true, sliderMinLabel = "Flat (1)", sliderMaxLabel = "Growing (5)"),
            ReflectionFieldSpec("purpose", "Purpose (meaningful why)", isSlider = true, sliderMinLabel = "Empty (1)", sliderMaxLabel = "Deep (5)"),
            ReflectionFieldSpec("boost", "How to raise the lowest one today", "e.g. Study at favorite sunny cafe for autonomy", isMultiline = true)
        )
    ),
    ReflectionExercise(
        id = "re_man_01",
        title = "Worthy Struggle Filter",
        purpose = "Test which goals deserve your limited time by weighing the struggle they demand.",
        instructions = listOf(
            "Name a goal you say you want.",
            "Describe the honest unglamorous daily struggle it requires.",
            "Rate how willing you genuinely are to love that process."
        ),
        completionCondition = "Define the daily struggle and rate willingness 1-5.",
        category = "The Subtle Art",
        estimatedMinutes = 8,
        tags = listOf("values", "clarity", "manson"),
        source = MindsetSources.classic("The Subtle Art of Not Giving a F*ck", "Mark Manson", "Ch 4"),
        fields = listOf(
            ReflectionFieldSpec("goal", "Goal under review", "e.g. Building a side business or marathon"),
            ReflectionFieldSpec("struggle", "Exact daily struggle required", "e.g. Rejection, early mornings, boring edits", isMultiline = true),
            ReflectionFieldSpec("willingness", "Willingness to embrace this daily struggle", isSlider = true, sliderMinLabel = "Low (1)", sliderMaxLabel = "All in (5)")
        )
    ),
    ReflectionExercise(
        id = "re_iki_01",
        title = "Ikigai Venn Lab",
        purpose = "Explore where joy, aptitude, contribution, and sustainability overlap.",
        instructions = listOf(
            "List 2-3 ideas in each of the four Ikigai circles.",
            "Look for a small overlap you can explore in 15 minutes this week."
        ),
        completionCondition = "Fill all four circles and name one micro-experiment.",
        category = "Ikigai",
        estimatedMinutes = 15,
        tags = listOf("ikigai", "purpose", "clarity"),
        source = MindsetSources.classic("Ikigai", "Héctor García & Francesc Miralles", "Ch 1"),
        fields = listOf(
            ReflectionFieldSpec("love", "What you LOVE doing", "e.g. Writing, mentoring, cooking..."),
            ReflectionFieldSpec("good", "What you are GOOD at", "e.g. Simplifying ideas, listening..."),
            ReflectionFieldSpec("need", "What your world NEEDS", "e.g. Practical encouragement, clarity..."),
            ReflectionFieldSpec("sustain", "What can SUPPORT you", "e.g. Teaching, product design..."),
            ReflectionFieldSpec("experiment", "Tiny overlap test this week", "e.g. Share a short guide with a friend")
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_bro_01",
        title = "BRAVING Trust Audit",
        purpose = "Strengthen reliability and trust using three core pillars from Brené Brown's BRAVING framework (Boundaries, Reliability, Accountability).",
        instructions = listOf(
            "Score Boundaries, Reliability, and Accountability from 1-5.",
            "Identify one specific micro-promise to honor cleanly this week."
        ),
        completionCondition = "Score trust dimensions and pick one micro-promise.",
        category = "Dare to Lead",
        estimatedMinutes = 12,
        tags = listOf("braving", "trust", "brown"),
        source = MindsetSources.classic("Dare to Lead", "Brené Brown", "BRAVING Trust"),
        interactiveMode = ReflectionInteractiveMode.RATING_SLIDERS,
        fields = listOf(
            ReflectionFieldSpec("context", "Person or self-trust area", "e.g. Accountability with workout partner"),
            ReflectionFieldSpec("boundaries", "Boundaries (clear limits)", isSlider = true, sliderMinLabel = "Fuzzy (1)", sliderMaxLabel = "Clear (5)"),
            ReflectionFieldSpec("reliability", "Reliability (doing what you say)", isSlider = true, sliderMinLabel = "Spotty (1)", sliderMaxLabel = "Rock solid (5)"),
            ReflectionFieldSpec("accountability", "Accountability (owning slips fast)", isSlider = true, sliderMinLabel = "Guarded (1)", sliderMaxLabel = "Open (5)"),
            ReflectionFieldSpec("micro_promise", "One micro-promise to keep cleanly today", "e.g. Send honest 6 PM check-in on time", isMultiline = true)
        )
    ),
    ReflectionExercise(
        id = "re_all_01",
        title = "Brain Dump & Next Action (GTD)",
        purpose = "Clear mental tension using Getting Things Done (GTD): turn floating projects into concrete physical next steps.",
        instructions = listOf(
            "Brain-dump every lingering task or open loop out of your head.",
            "Rewrite your #1 stuck item into a single physical Next Action you can export straight to To-Do."
        ),
        completionCondition = "Capture open loops and write one physical next action.",
        category = "Getting Things Done",
        estimatedMinutes = 15,
        tags = listOf("gtd", "next action", "clarity"),
        source = MindsetSources.classic("Getting Things Done", "David Allen", "Ch 2-5"),
        fields = listOf(
            ReflectionFieldSpec("brain_dump", "Open loops out of your head", "List tasks, errands, replies...", isMultiline = true),
            ReflectionFieldSpec("next_action", "Next physical step (< 5 min)", "e.g. Open tax portal and download annual statement")
        ),
        supportsTaskExport = true
    ),
    ReflectionExercise(
        id = "re_rui_01",
        title = "Four Agreements Daily Check",
        purpose = "Calm inner noise by practicing clear speech, detachment, questions, and honest effort.",
        instructions = listOf(
            "Choose which agreement needs focus most today (Impeccable Word, Don't Take Personally, Don't Assume, Always Do Your Best).",
            "Write how you will live it in one concrete moment today."
        ),
        completionCondition = "Choose your focus agreement and today's real-life check.",
        category = "The Four Agreements",
        estimatedMinutes = 5,
        tags = listOf("agreements", "compassion", "ruiz"),
        source = MindsetSources.classic("The Four Agreements", "Don Miguel Ruiz", "Agreements 1-4"),
        fields = listOf(
            ReflectionFieldSpec("agreement", "Focus agreement today", "e.g. Agreement 4: Always Do Today's Best"),
            ReflectionFieldSpec("practice", "Where you will apply it today", "e.g. Do a calm 10-min best despite feeling tired", isMultiline = true)
        )
    )
)

object MindsetReflectionsData {
    val allReflections: List<ReflectionExercise> by lazy {
        atomicReflections() + companionReflections()
    }
}
