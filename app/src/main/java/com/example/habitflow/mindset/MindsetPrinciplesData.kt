package com.example.habitflow.mindset

private fun atomicPrinciples(): List<MindsetPrinciple> = listOf(
    MindsetPrinciple(
        id = "p_01",
        title = "The Four-Stage Habit Loop",
        category = "Fundamentals",
        summary = "Every habit flows through Cue (trigger), Craving (want for a state change), Response (action or thought), and Reward (satisfaction and reinforcement).",
        whyItWorks = "Your brain scans for cues to predict rewards. Without all four stages, a behavior won't repeat or automate.",
        actionSteps = listOf(
            "Pick one daily habit you already run automatically.",
            "Map its four stages: Cue, internal Craving, Response, and Reward.",
            "Identify which stage you can modify using the Four Laws."
        ),
        example = "Morning coffee: waking groggy (Cue) → craving alertness (Craving) → brewing coffee (Response) → feeling awake (Reward).",
        commonMistakes = "Thinking the reward is the object itself rather than the state change, or confusing cue with craving.",
        quickExercise = "Pick one morning habit and write down its four stages in 5 minutes.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("habit loop", "systems", "fundamentals"),
        source = MindsetSources.atomicHabits("Ch 3"),
        taskSuggestion = "Write out the Cue, Craving, Response, and Reward of one habit"
    ),
    MindsetPrinciple(
        id = "p_02",
        title = "Unified Four Laws Framework",
        category = "4 Laws",
        summary = "Map each stage of the habit loop to a law: Make It Obvious, Attractive, Easy, and Satisfying—and invert them to break bad habits.",
        whyItWorks = "It gives you a concrete design checklist for any habit instead of relying on mood or vague willpower.",
        actionSteps = listOf(
            "Score your target habit 1-5 on Obvious, Attractive, Easy, and Satisfying.",
            "Strengthen whichever law scored lowest first.",
            "To break a bad habit, invert all four: Invisible, Unattractive, Difficult, Unsatisfying."
        ),
        example = "Want to read more? Book on pillow (Obvious), cozy corner (Attractive), read 1 page (Easy), log streak (Satisfying).",
        commonMistakes = "Trying to push harder on Law 3 (effort) while ignoring Law 1 (visibility of cues).",
        quickExercise = "Rate one habit 1-5 on each of the 4 Laws and pick one upgrade.",
        estimatedMinutes = 6,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("four laws", "systems", "framework"),
        source = MindsetSources.atomicHabits("Ch 3")
    ),
    MindsetPrinciple(
        id = "p_03",
        title = "1% Better Every Day & Compounding",
        category = "Fundamentals",
        summary = "Improving 1% daily compounds to nearly 38× better in a year (1.01^365 = 37.78), while slipping 1% daily shrinks toward zero.",
        whyItWorks = "Habits behave like compound interest—small differences seem invisible today yet multiply dramatically over years.",
        actionSteps = listOf(
            "Choose one domain: health, learning, or finances.",
            "Identify a realistic 1% tweak (5 extra minutes of study or one glass of water).",
            "Track daily and trust compounding through flat early weeks."
        ),
        example = "From 2003 onward, British Cycling director Dave Brailsford improved overlooked details—pillows, handwashing, and bike maintenance—by small margins, turning decades of weak results into Olympic and Tour de France dominance.",
        commonMistakes = "Expecting linear results in week one or discarding tiny habits as 'too small to matter'.",
        quickExercise = "List three 1% tweaks you can execute today in under 5 minutes.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("1%", "compounding", "consistency"),
        source = MindsetSources.atomicHabits("Ch 1"),
        habitPrefill = HabitPrefill("do a 5-minute 1% practice", "after breakfast", "a steady improver", "1% better every day", "📈")
    ),
    MindsetPrinciple(
        id = "p_04",
        title = "Plateau of Latent Potential",
        category = "Mindset",
        summary = "Visible outcomes lag behind steady effort—like warming an ice cube from -4°C to -0.5°C (25°F to 31°F) before the stored heat melts it at 0°C (32°F).",
        whyItWorks = "Understanding this early gap—called the Valley of Disappointment, where real progress trails your expectations—keeps you from quitting right before a tipping point.",
        actionSteps = listOf(
            "Expect an initial flat period between starting effort and visible payoff.",
            "Track consistency metrics (reps shown up) rather than lagging outcome metrics.",
            "Commit to persisting past 14-30 days before judging results."
        ),
        example = "Bamboo spends years growing roots underground before shooting up to roughly 27 m (90 ft) in weeks.",
        commonMistakes = "Switching strategies prematurely during the flat early stretch.",
        quickExercise = "Name one habit currently in the early flat phase and write down 3 invisible gains banked so far.",
        estimatedMinutes = 7,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("plateau", "patience", "consistency"),
        source = MindsetSources.atomicHabits("Ch 1"),
        taskSuggestion = "List 3 stored invisible gains for a habit feeling slow"
    ),
    MindsetPrinciple(
        id = "p_05",
        title = "Systems Over Goals",
        category = "Systems",
        summary = "Goals set direction, yet systems create daily progress and avoid the post-goal happiness trap and yo-yo cycle.",
        whyItWorks = "Winners and losers often share the same goals; what separates them is the repeatable daily system.",
        actionSteps = listOf(
            "Write down one major goal you are chasing.",
            "Translate it into the daily or weekly repeatable process that produces it.",
            "Measure success today strictly by following your system."
        ),
        example = "Goal: write a book. System: write 200 words every morning at 8 AM after coffee.",
        commonMistakes = "Abandoning all direction or turning the daily system so rigid that one busy day breaks it.",
        quickExercise = "Rewrite two outcome goals into concrete daily systems right now.",
        estimatedMinutes = 6,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("systems", "goals", "planning"),
        source = MindsetSources.atomicHabits("Ch 1"),
        taskSuggestion = "Rewrite two goals into daily repeatable systems"
    ),
    MindsetPrinciple(
        id = "p_06",
        title = "Identity-Based Habits",
        category = "Identity",
        summary = "Focus on who you wish to become (Identity) rather than merely Outcomes or Processes—every repetition casts a vote for that identity.",
        whyItWorks = "When behavior aligns with pride and self-image ('I am a runner'), maintaining the habit becomes self-reinforcing.",
        actionSteps = listOf(
            "Decide the exact type of person you want to become.",
            "Prove it to yourself with tiny, unmistakable daily wins.",
            "Shift self-talk from 'I'm trying to...' to 'I am the type of person who...'"
        ),
        example = "Saying 'No thanks, I'm not a smoker' signals a deeper identity shift than 'I'm trying to quit.'",
        commonMistakes = "Setting vague identities or trying to force outcomes without updating your inner story.",
        quickExercise = "Write 'I am the type of person who...' plus 3 small votes proving it this week.",
        estimatedMinutes = 8,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("identity", "votes", "mindset"),
        source = MindsetSources.atomicHabits("Ch 2"),
        habitPrefill = HabitPrefill("cast one small daily vote", "at 8:00 AM in my room", "someone who keeps promises", "Identity proof", "✦")
    ),
    MindsetPrinciple(
        id = "p_07",
        title = "Habits Scorecard & Pointing-and-Calling",
        category = "Law 1: Obvious",
        summary = "List your daily routines in order and label each + (helpful), - (harmful), or = (neutral) to bring autopilot behaviors into clear view.",
        whyItWorks = "Modeled on Japanese railway Pointing-and-Calling—where conductors literally point at signals and call out checks (cutting errors by up to 85% in safety tests)—naming actions brings autopilot habits into awareness.",
        actionSteps = listOf(
            "List every behavior from waking up to going to sleep in chronological order.",
            "Label each +, -, or = based on whether it serves who you want to become.",
            "Circle the first 1-2 negative triggers to address."
        ),
        example = "Wake up (=), check social media 20 min (-), make bed (+), brew coffee (=).",
        commonMistakes = "Judging yourself harshly instead of observing neutrally like a scientist.",
        quickExercise = "Complete a quick scorecard for your morning from wake-up until noon.",
        estimatedMinutes = 10,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("scorecard", "awareness", "obvious"),
        source = MindsetSources.atomicHabits("Ch 4"),
        taskSuggestion = "Audit morning habits with +, -, and = tags"
    ),
    MindsetPrinciple(
        id = "p_08",
        title = "Implementation Intention",
        category = "Law 1: Obvious",
        summary = "Pre-commit to exact timing and location: 'I will [BEHAVIOR] at [TIME] in [LOCATION].'",
        whyItWorks = "Deciding in advance eliminates decision fatigue and creates a clear trigger—boosting exercise follow-through from 35–38% to 91% in a two-week British study.",
        actionSteps = listOf(
            "Pick one habit you keep putting off.",
            "Fill in exact behavior, exact clock time, and exact room or place.",
            "Enter that cue and reminder right inside PebbleShift."
        ),
        example = "I will meditate for 2 minutes at 7:00 AM on my living room cushion.",
        commonMistakes = "Leaving timing vague ('later today') or trying to schedule five intentions at once.",
        quickExercise = "Write two crisp implementation intentions for tomorrow.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("implementation intention", "cue", "obvious"),
        source = MindsetSources.atomicHabits("Ch 5"),
        habitPrefill = HabitPrefill("meditate for 2 minutes", "at 7:00 AM in my living room", "a calm person", "Clear time and place", "🧘")
    ),
    MindsetPrinciple(
        id = "p_09",
        title = "Habit Stacking",
        category = "Law 1: Obvious",
        summary = "Chain a new behavior straight onto an already automatic habit: 'After [CURRENT HABIT], I will [NEW HABIT].'",
        whyItWorks = "Existing routines already fire reliably every day, giving your new habit an effortless neural anchor.",
        actionSteps = listOf(
            "List 5 daily habits you already perform automatically.",
            "Match your new habit to an anchor with the exact same frequency.",
            "Test chaining 2-3 tiny steps into a morning or evening stack."
        ),
        example = "After I pour my morning coffee, I will meditate for 1 minute → after I meditate, I will write 1 gratitude line.",
        commonMistakes = "Stacking a once-a-week task onto a daily routine, or making the cue too vague.",
        quickExercise = "Build 3 small stacks for morning, workday transition, and bedtime.",
        estimatedMinutes = 6,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("habit stacking", "cue", "obvious"),
        source = MindsetSources.atomicHabits("Ch 5"),
        habitPrefill = HabitPrefill("write 1 gratitude sentence", "after pouring morning coffee", "a grateful person", "Habit stack", "☕")
    ),
    MindsetPrinciple(
        id = "p_10",
        title = "Environment Design & Sacred Spaces",
        category = "Law 1: Obvious",
        summary = "Design your surroundings so good cues sit directly in plain sight, and reserve one physical space for one clear purpose.",
        whyItWorks = "Visual cues steer automatic choices far more powerfully than pep talks; one-space-one-use keeps brain associations crisp.",
        actionSteps = listOf(
            "Place tools for good habits right in your path (book on pillow, water on desk).",
            "Dedicate specific zones: bed strictly for sleep, desk strictly for deep work.",
            "Use smaller plates or eye-level placement to nudge healthy defaults."
        ),
        example = "Placing bottled water in baskets and fridges throughout the Massachusetts General Hospital cafeteria boosted water sales by 25.8% and reduced soda sales by 11.4% without a single lecture.",
        commonMistakes = "Working or scrolling in bed, or keeping your guitar packed inside a closet.",
        quickExercise = "Redesign one room in 10 minutes: place one good cue front-and-center.",
        estimatedMinutes = 10,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("environment", "cues", "obvious"),
        source = MindsetSources.atomicHabits("Ch 6"),
        taskSuggestion = "Place one good habit trigger directly in your line of sight"
    ),
    MindsetPrinciple(
        id = "p_11",
        title = "Make It Invisible (Avoidance Self-Control)",
        category = "Law 1: Inversion",
        summary = "Break bad habits by removing their cues from your sight and reducing exposure rather than testing raw willpower.",
        whyItWorks = "Once a trigger is out of sight, the craving cycle never sparks—just as changing contexts collapsed relapse among returning veterans.",
        actionSteps = listOf(
            "List the visual or digital triggers sparking an unwanted habit.",
            "Delete apps, hide remotes, or keep tempting foods out of the house.",
            "Use one-time resets so temptation doesn't require daily resistance."
        ),
        example = "Leaving your phone charging in another room while working eliminates dozens of willpower checks per hour.",
        commonMistakes = "Keeping snacks on your counter or distracting apps on your dock while hoping to resist.",
        quickExercise = "Hide or remove one distraction cue for the next 24 hours.",
        estimatedMinutes = 3,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("invisible", "self-control", "environment"),
        source = MindsetSources.atomicHabits("Ch 7"),
        taskSuggestion = "Remove one bad habit trigger from plain sight for 24 hours"
    ),
    MindsetPrinciple(
        id = "p_12",
        title = "Temptation Bundling",
        category = "Law 2: Attractive",
        summary = "Pair an activity you WANT to do with a habit you NEED to do: 'Only do [WANT] while doing [NEED].'",
        whyItWorks = "It borrows dopamine anticipation from something you already enjoy and uses it to pull you into a necessary routine.",
        actionSteps = listOf(
            "List 3 enjoyable wants (podcasts, shows, specialty tea).",
            "List 3 needed habits (walking, cleaning, inbox sorting).",
            "Create a strict rule: enjoy that want only during the needed habit."
        ),
        example = "Engineering student Ronan Byrne wired his stationary bike so Netflix only played while pedaling fast enough.",
        commonMistakes = "Still indulging in the 'want' when skipping the habit, which breaks the rule.",
        quickExercise = "Set up one only-while Temptation Bundle for this week.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("temptation bundling", "attractive", "motivation"),
        source = MindsetSources.atomicHabits("Ch 8"),
        taskSuggestion = "Pick one show or podcast reserved strictly for workouts or chores"
    ),
    MindsetPrinciple(
        id = "p_13",
        title = "Make Good Cues More Inviting",
        category = "Law 2: Attractive",
        summary = "Upgrade the sensory appeal of good habits—using exaggerated, inviting cues called supernormal stimuli—so anticipation kicks in before you start.",
        whyItWorks = "Just as biologist Niko Tinbergen's herring gull chicks pecked harder at bright red dots on cardboard beaks than at real ones, appealing setups spark stronger desire to act.",
        actionSteps = listOf(
            "Notice what makes a good habit feel dreary or sterile.",
            "Add one sensory upgrade: great lighting, favorite mug, inviting playlist, crisp gear.",
            "Focus on the upbeat feeling you look forward to right as you begin."
        ),
        example = "Keeping a cold, sleek water bottle on your desk and a cozy chair exclusively for evening reading.",
        commonMistakes = "Making a habit prettier while leaving it buried behind five steps of friction.",
        quickExercise = "Upgrade one sensory detail of your toughest habit today.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("dopamine", "attractive", "motivation"),
        source = MindsetSources.atomicHabits("Ch 8")
    ),
    MindsetPrinciple(
        id = "p_14",
        title = "Harness Your Tribe (Close, Many, Powerful)",
        category = "Law 2: Attractive",
        summary = "We absorb habits from people close to us, the wider crowd, and admired role models—join tribes where your desired behavior is normal.",
        whyItWorks = "Belonging drives human behavior; swimming with the current of a supportive group makes consistency effortless.",
        actionSteps = listOf(
            "Notice which habits your closest circle currently normalizes.",
            "Join a community (run club, study group, reading circle) where your target habit is standard.",
            "Build shared identity and friendly encouragement inside that group."
        ),
        example = "Educator László Polgár built an immersive family chess culture that raised three prodigies—including Grandmasters Susan and Judit Polgár—showing how deeply norms shape excellence.",
        commonMistakes = "Trying to change completely alone inside an environment that mocks or ignores the habit.",
        quickExercise = "Identify one supportive group or peer you can connect with this week.",
        estimatedMinutes = 8,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("tribe", "social", "attractive"),
        source = MindsetSources.atomicHabits("Ch 9"),
        taskSuggestion = "Message a friend or join a group modeling your target habit"
    ),
    MindsetPrinciple(
        id = "p_15",
        title = "Underlying Motives & Mindset Reframing",
        category = "Law 2: Attractive",
        summary = "Habits express timeless human motives; shift cravings by changing the meaning you attach—turning 'I have to' into 'I get to.'",
        whyItWorks = "Craving arises from how you interpret a cue. Highlighting benefits of good choices replaces resentment with gratitude.",
        actionSteps = listOf(
            "Spot chores or habits wrapped in 'I have to' pressure.",
            "Rewrite them as 'I get to [habit] because [real benefit].'",
            "To break bad habits, highlight the immediate downsides of giving in."
        ),
        example = "Instead of 'I have to wake up to run,' try 'I get to build stamina and enjoy quiet morning air.'",
        commonMistakes = "Repeating hollow slogans without connecting to a personal benefit you truly feel.",
        quickExercise = "Reframe 3 'I have to' items into 'I get to' statements right now.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("reframing", "motives", "mindset"),
        source = MindsetSources.atomicHabits("Ch 10"),
        taskSuggestion = "Reframe 3 stressful obligations with 'I get to...' language"
    ),
    MindsetPrinciple(
        id = "p_16",
        title = "Quantity Precedes Quality (Reps Over Planning)",
        category = "Law 3: Easy",
        summary = "Habits wire through frequency of repetitions, not elapsed days or endless planning—distinguish motion from real action.",
        whyItWorks = "Repeated practice produces real skill faster than planning alone—in University of Florida professor Jerry Uelsmann's photography class, students graded purely on photo count shot better images than those chasing one 'perfect' frame.",
        actionSteps = listOf(
            "Catch yourself stuck in research, reading, or optimizing (motion).",
            "Set a simple repetition count target instead of a perfection standard.",
            "Start with a minimum viable rep even on messy days."
        ),
        example = "Writing 5 rough paragraphs this week teaches more than tinkering with an outline for a month.",
        commonMistakes = "Mistaking feeling busy in planning mode for actual habit progress.",
        quickExercise = "Spend 5 minutes doing an intentionally imperfect rep on a habit you've over-planned.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("reps", "action", "easy"),
        source = MindsetSources.atomicHabits("Ch 11"),
        habitPrefill = HabitPrefill("practice 5 quick imperfect reps", "at 6:00 PM at my desk", "an action-oriented learner", "Frequency builds automaticity", "⚡")
    ),
    MindsetPrinciple(
        id = "p_17",
        title = "Law of Least Effort & Friction Design",
        category = "Law 3: Easy",
        summary = "Reduce physical and mental steps for good habits and increase friction for bad ones; prime your environment in advance.",
        whyItWorks = "We naturally default to the lowest-energy option available right in the moment.",
        actionSteps = listOf(
            "Count every step needed to start your target habit.",
            "Eliminate 2 steps ahead of time (lay clothes out, prep bottle, leave book open).",
            "Add 2-3 friction steps to unwanted habits (unplug TV, move snacks high, log out of apps)."
        ),
        example = "Keeping a guitar on a stand in the living room instead of zipped in a closet makes you far more likely to pick it up and practice.",
        commonMistakes = "Trying to overpower high-friction routines with morning motivation.",
        quickExercise = "Count steps to one good habit and remove 2 friction points tonight.",
        estimatedMinutes = 8,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("friction", "least effort", "easy"),
        source = MindsetSources.atomicHabits("Ch 12"),
        taskSuggestion = "Prime tomorrow's environment tonight by laying out gear"
    ),
    MindsetPrinciple(
        id = "p_18",
        title = "The Two-Minute Gateway Rule",
        category = "Law 3: Easy",
        summary = "Scale every new habit down until starting takes under two minutes, mastering the art of showing up before optimizing.",
        whyItWorks = "Once a 2-minute entry ritual becomes automatic—like choreographer Twyla Tharp's habit of simply stepping into a 5:30 AM cab to the gym—momentum carries the rest of the session.",
        actionSteps = listOf(
            "Shrink your big habit into a 2-minute gateway version.",
            "Repeat only the gateway until showing up feels automatic.",
            "Gradually expand duration once the identity and rhythm lock in."
        ),
        example = "“Study for exam” → “Open my notes.” “Run 5 km” → “Put on running shoes and step outside.”",
        commonMistakes = "Dismissing 2 minutes as 'too small' and burning out on day 4 of an ambitious plan.",
        quickExercise = "Define a 2-minute gateway for your most avoided habit and do it now.",
        estimatedMinutes = 2,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("two-minute rule", "gateway", "easy"),
        source = MindsetSources.atomicHabits("Ch 13"),
        habitPrefill = HabitPrefill("open my notes for 2 minutes", "at 7:00 PM at my desk", "a consistent student", "Two-minute gateway", "📓")
    ),
    MindsetPrinciple(
        id = "p_19",
        title = "Shape Decisive Moments",
        category = "Law 3: Easy",
        summary = "Identify daily fork-in-the-road choices—like walking in after work or choosing what to open first—and pre-design their default.",
        whyItWorks = "Tiny 30-second decisions set the trajectory for hours afterward.",
        actionSteps = listOf(
            "Spot 3 daily transition forks (waking up, arriving home, post-dinner).",
            "Decide a clear automatic default for each fork ahead of time.",
            "Keep the good path prepped right where the fork happens."
        ),
        example = "Brushing teeth immediately after dinner serves as a decisive moment closing the kitchen for the night.",
        commonMistakes = "Leaving high-risk afternoon or evening transitions completely unscripted.",
        quickExercise = "Map tomorrow's 3 key transition moments and pre-decide your good default.",
        estimatedMinutes = 6,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("decisive moments", "systems", "easy"),
        source = MindsetSources.atomicHabits("Ch 13"),
        taskSuggestion = "Pre-decide your default habit for arriving home tomorrow"
    ),
    MindsetPrinciple(
        id = "p_20",
        title = "Commitment Devices (Ulysses Contracts)",
        category = "Law 3: Inversion",
        summary = "A commitment device (also called a Ulysses contract, after the myth of Ulysses tying himself to his ship's mast) is a one-time choice today that restricts future bad options.",
        whyItWorks = "It locks in self-control while your head is clear—just as author Victor Hugo had all his outdoor clothes locked away except a large shawl so he would stay inside and finish The Hunchback of Notre-Dame.",
        actionSteps = listOf(
            "Pinpoint where future-you consistently caves to temptation.",
            "Pick an upfront lock: website blocker, smaller dishes, automatic savings transfer, non-refundable class.",
            "Activate it once so it keeps protecting you silently."
        ),
        example = "Buying smaller dinner plates once lowers portions effortlessly every evening; software blockers lock distracting feeds.",
        commonMistakes = "Setting weak locks that can be undone in two careless taps.",
        quickExercise = "Put one simple commitment device in place today (e.g., alarm across the room).",
        estimatedMinutes = 8,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("commitment device", "automation", "discipline"),
        source = MindsetSources.atomicHabits("Ch 14"),
        taskSuggestion = "Put your alarm or phone charger across the room tonight"
    ),
    MindsetPrinciple(
        id = "p_21",
        title = "Cardinal Rule: Reward Immediately",
        category = "Law 4: Satisfying",
        summary = "Because brains prioritize immediate feedback over distant rewards, add a tiny instant payoff to healthy habits and an immediate cost to bad ones.",
        whyItWorks = "It bridges the timing mismatch where exercise takes effort today for future health while junk food delights today for a future cost.",
        actionSteps = listOf(
            "Notice habits whose real payoff sits weeks or months away.",
            "Attach an immediate, healthy reward right after finishing (pleasant tea, check-off animation, progress jar).",
            "Ensure the immediate reward supports rather than cancels the habit."
        ),
        example = "In a Karachi, Pakistan public health study, supplying families with free rich-lathering, pleasant-scented soap (compared to control households without it) gave handwashing an instant reward and sharply reduced child illness.",
        commonMistakes = "Rewarding a workout with an impulsive binge that undermines the goal.",
        quickExercise = "Pair one delayed-reward habit with a clean, immediate 1-minute celebration today.",
        estimatedMinutes = 4,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("reward", "satisfying", "cardinal rule"),
        source = MindsetSources.atomicHabits("Ch 15")
    ),
    MindsetPrinciple(
        id = "p_22",
        title = "Visual Habit Tracking",
        category = "Law 4: Satisfying",
        summary = "Make progress unmistakable and immediately satisfying by marking completions visually—like paper clips, calendar X's, or PebbleShift streaks.",
        whyItWorks = "Tracking acts on three laws at once: it stays obvious, motivates visually, and feels satisfying right when you finish.",
        actionSteps = listOf(
            "Track only your most important 2-4 habits consistently.",
            "Record completion right after performing the habit—never at week's end.",
            "Keep tracking honest and straightforward."
        ),
        example = "Stockbroker Trent Dyrsmid kept 120 paper clips in one jar and moved one per call—building a thriving practice.",
        commonMistakes = "Tracking too many habits at once or caring more about the streak number than actual quality.",
        quickExercise = "Log today's PebbleShift habits immediately after finishing each one.",
        estimatedMinutes = 3,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("tracking", "satisfying", "streaks"),
        source = MindsetSources.atomicHabits("Ch 16")
    ),
    MindsetPrinciple(
        id = "p_23",
        title = "Never Miss Twice Recovery Rule",
        category = "Law 4: Satisfying",
        summary = "Accept that single slips happen, and protect momentum by never allowing two consecutive missed scheduled days.",
        whyItWorks = "One miss is an exception; two starts eroding identity and forms a competing habit of skipping.",
        actionSteps = listOf(
            "Drop all-or-nothing guilt the instant you miss a day.",
            "Pre-define a tiny 2-minute floor version strictly for low-energy recovery days.",
            "Return at the very next scheduled slot no matter how small."
        ),
        example = "If a crazy Monday wipes out your workout, Tuesday becomes non-negotiable—even if it's just 10 push-ups.",
        commonMistakes = "Letting one missed day turn into 'I ruined the streak, so I'll restart next month.'",
        quickExercise = "Write down your 2-minute comeback version for your top habit.",
        estimatedMinutes = 4,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("never miss twice", "recovery", "consistency"),
        source = MindsetSources.atomicHabits("Ch 16")
    ),
    MindsetPrinciple(
        id = "p_24",
        title = "Habit Contracts & Accountability Partners",
        category = "Law 4: Inversion",
        summary = "Write down your habit commitment with an explicit consequence and have a trusted partner hold you to it.",
        whyItWorks = "Immediate social accountability and tangible stakes make breaking a promise noticeably painful right away.",
        actionSteps = listOf(
            "State your exact habit, schedule, and clear check-in times.",
            "Choose a meaningful, immediate penalty if you miss.",
            "Share the contract with one dependable friend or partner."
        ),
        example = "Entrepreneur Bryan Harris signed a weight-loss and food-tracking contract with his wife and personal trainer—paying immediate cash penalties whenever he skipped a daily log or dress-code goal.",
        commonMistakes = "Picking a partner who lets you off the hook or keeping penalties vague.",
        quickExercise = "Draft a 1-sentence contract and share it with an accountability buddy.",
        estimatedMinutes = 8,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("accountability", "contract", "satisfying"),
        source = MindsetSources.atomicHabits("Ch 17"),
        taskSuggestion = "Text a weekly habit promise to an accountability friend"
    ),
    MindsetPrinciple(
        id = "p_25",
        title = "Truth About Talent & Habit Fit",
        category = "Advanced",
        summary = "Genes and personality shape where progress flows naturally—explore multiple avenues, then specialize where aptitude meets interest.",
        whyItWorks = "Aligning your habits with natural strengths—like Olympic swimmer Michael Phelps in water versus middle-distance runner Hicham El Guerrouj on the track—lowers struggle dramatically.",
        actionSteps = listOf(
            "Sample several forms of a habit (e.g., running vs. cycling vs. swimming).",
            "Score each 1-5 on natural curiosity, ease, and flow.",
            "Double down on high-fit routines and match them to your Big Five personality traits (openness, conscientiousness, extroversion, agreeableness, and emotional sensitivity)."
        ),
        example = "An introvert forced into loud networking events thrives far faster building deep writing or 1-on-1 coffee habits.",
        commonMistakes = "Using talent as an excuse not to try, or grinding forever in a badly mismatched method.",
        quickExercise = "Rate 4 current or prospective habits 1-5 on natural ease and energy.",
        estimatedMinutes = 6,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("talent", "fit", "advanced"),
        source = MindsetSources.atomicHabits("Ch 18")
    ),
    MindsetPrinciple(
        id = "p_26",
        title = "The Goldilocks Rule (~4% Challenge Edge)",
        category = "Advanced",
        summary = "Peak motivation happens when tasks feel just manageable—a sweet spot roughly 4% beyond your current skill—paired with clear feedback.",
        whyItWorks = "That gentle stretch avoids both routine boredom and overwhelming anxiety, making deep focus feel natural.",
        actionSteps = listOf(
            "Notice when a mature habit feels flat or robotic.",
            "Raise the bar slightly (around 4–5% more reps, speed, or focus depth) while keeping success realistic.",
            "Track clear feedback so progress stays tangible."
        ),
        example = "Playing tennis against someone roughly equal creates electric focus—unlike facing a toddler or a touring pro.",
        commonMistakes = "Keeping difficulty identical for months until boredom sets in, or doubling difficulty overnight.",
        quickExercise = "Nudge one easy habit slightly harder (about 4–5%) for this week.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("goldilocks", "flow", "advanced"),
        source = MindsetSources.atomicHabits("Ch 19")
    ),
    MindsetPrinciple(
        id = "p_27",
        title = "Review & Deliberate Practice",
        category = "Advanced",
        summary = "Counteract the downside of automation—mindless drift and hidden errors—with scheduled weekly and annual reviews.",
        whyItWorks = "Automaticity frees mental space, yet without deliberate reflection performance quietly plateaus or slips.",
        actionSteps = listOf(
            "Pick a consistent 10-minute weekly reflection window (e.g., Sunday evening).",
            "Ask: What went well? Which routine turned sloppy? What needs a 1% fix?",
            "Hold an annual identity check to adjust your system to who you're becoming."
        ),
        example = "NBA coach Pat Riley had his Los Angeles Lakers track individual effort stats every game so past wins would not breed complacency.",
        commonMistakes = "Equating an unbroken streak with continuous growth when form or purpose has drifted.",
        quickExercise = "Schedule 10 minutes this Sunday to check if your habits match your desired identity.",
        estimatedMinutes = 10,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("review", "mastery", "advanced"),
        source = MindsetSources.atomicHabits("Ch 20"),
        taskSuggestion = "Schedule a 10-minute Sunday habit reflection"
    ),
    MindsetPrinciple(
        id = "p_28",
        title = "Motivation Waves & Context Stability",
        category = "Law 1: Obvious",
        summary = "Because motivation fluctuates wildly, build a stable physical and digital context that carries you through low-energy days.",
        whyItWorks = "Consistent triggers fire habits cleanly even when inspiration dips.",
        actionSteps = listOf(
            "Audit five core zones: home entry, kitchen, bedroom, desk, and phone home screen.",
            "Remove conflicting triggers from each zone.",
            "Anchor habits to steady daily times and spots."
        ),
        example = "Always journaling in the same morning chair makes sitting down trigger writing within seconds.",
        commonMistakes = "Waiting to 'feel inspired' before tidying the space where habits happen.",
        quickExercise = "Audit your desk and phone home screen for one cue upgrade.",
        estimatedMinutes = 7,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("environment", "motivation", "stability"),
        source = MindsetSources.atomicHabits("Ch 6")
    ),
    MindsetPrinciple(
        id = "p_29",
        title = "Little Lessons From the Four Laws",
        category = "Fundamentals",
        summary = "Awareness comes before desire; happiness is the space between one desire fulfilled and the next; peace arrives when chasing external applause stops.",
        whyItWorks = "These reflections connect habit design to emotional calm so routines serve your life instead of creating anxious perfectionism.",
        actionSteps = listOf(
            "Notice when craving pulls you toward mindless consumption.",
            "Pause to enjoy completing a small habit without immediately chasing the next rush.",
            "Keep your core system joyful and humane."
        ),
        example = "Savoring a completed reading session rather than instantly picking up your phone for novelty.",
        commonMistakes = "Turning self-improvement into endless dissatisfaction with the present.",
        quickExercise = "Take three slow breaths right after finishing your next habit to savor the win.",
        estimatedMinutes = 3,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("mindset", "awareness", "fundamentals"),
        source = MindsetSources.atomicHabits("Appendix · Little Lessons")
    ),
    MindsetPrinciple(
        id = "p_30",
        title = "Apply the Four Laws to Work & Family",
        category = "Advanced",
        summary = "Apply the Four Laws beyond personal routines—making helpful tools obvious and easy for teams or modeling calm habits at home.",
        whyItWorks = "Systems and environments shape teams and households just as strongly as individuals.",
        actionSteps = listOf(
            "Make desired group habits visible and frictionless in shared spaces.",
            "Model consistency quietly rather than lecturing.",
            "Celebrate team or family small wins promptly."
        ),
        example = "Putting a shared water pitcher and fruit bowl in the kitchen nudges the whole household naturally.",
        commonMistakes = "Trying to nag people into habits while leaving the shared environment chaotic.",
        quickExercise = "Improve one shared table, inbox, or workspace cue for people around you.",
        estimatedMinutes = 7,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("business", "family", "environment"),
        source = MindsetSources.atomicHabits("Appendix")
    )
)

private fun companionPrinciples(): List<MindsetPrinciple> = listOf(
    MindsetPrinciple(
        id = "cp_01",
        title = "The Cue-Routine-Reward Habit Loop",
        category = "Habit Science",
        summary = "The basal ganglia (the deep brain region that runs autopilot routines) stores Cue → Routine → Reward loops so habits save mental effort—even when conscious memory fades.",
        whyItWorks = "Pinpointing the exact craving behind a routine exposes what actually needs to be satisfied.",
        actionSteps = listOf(
            "Identify the cue: location, time, emotional state, other people, or immediately preceding action.",
            "Name the routine behavior.",
            "Experiment with different rewards to discover the true craving."
        ),
        example = "Pepsodent used the feeling of film on teeth as the cue and a cool mint tingle as the immediate reward, turning daily brushing into a widespread craving.",
        commonMistakes = "Attacking the routine blindly without identifying what emotional reward it provides.",
        quickExercise = "Map one stubborn habit across Cue, Routine, Reward, and Craving.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("habit loop", "craving", "systems"),
        source = MindsetSources.classic("The Power of Habit", "Charles Duhigg", "Ch 1-2")
    ),
    MindsetPrinciple(
        id = "cp_02",
        title = "Golden Rule of Habit Change",
        category = "Habit Science",
        summary = "Keep the old cue and the old reward intact, and replace only the middle routine—reinforced by belief in a community.",
        whyItWorks = "Replacing an existing neural pathway is far easier than erasing a craving completely.",
        actionSteps = listOf(
            "Keep the exact trigger (e.g., 3 PM slump) and desired reward (mental reset).",
            "Choose a healthier substitute routine delivering a similar reset.",
            "Lean on a friend or group to reinforce belief during stressful weeks."
        ),
        example = "Swapping an afternoon cookie run for a brisk 5-minute chat and tea break.",
        commonMistakes = "Trying to quit a habit cold turkey with nothing replacing its emotional payoff.",
        quickExercise = "Rewrite one unwanted habit using the Cue → New Routine → Same Reward blueprint.",
        estimatedMinutes = 7,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("replacement", "habit loop", "systems"),
        source = MindsetSources.classic("The Power of Habit", "Charles Duhigg", "Ch 3")
    ),
    MindsetPrinciple(
        id = "cp_03",
        title = "Keystone Habits Cascade",
        category = "Habit Science",
        summary = "Certain high-leverage 'keystone' habits naturally ignite positive spillover across nutrition, sleep, focus, and mood.",
        whyItWorks = "Keystones create early small wins and reshape self-belief, shifting surrounding routines effortlessly.",
        actionSteps = listOf(
            "Audit which single habit improves your entire day when done (movement, sleep cutoff, bed-making).",
            "Commit to protecting that one keystone for 30 days first.",
            "Watch downstream choices improve naturally."
        ),
        example = "When Paul O'Neill became CEO of aluminum maker Alcoa, he focused first on worker safety—sparking communication upgrades that lifted company performance across the board.",
        commonMistakes = "Trying to overhaul six habits simultaneously instead of anchoring one keystone.",
        quickExercise = "Choose your #1 keystone habit for the next 30 days.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("keystone", "systems", "momentum"),
        source = MindsetSources.classic("The Power of Habit", "Charles Duhigg", "Ch 4"),
        habitPrefill = HabitPrefill("move for 15 minutes", "at 7:30 AM outdoors", "an energetic person", "Keystone habit", "🔑")
    ),
    MindsetPrinciple(
        id = "cp_04",
        title = "Fixed vs. Growth Mindset",
        category = "Mindset",
        summary = "A fixed mindset protects looking smart and avoids failure; a growth mindset treats effort and feedback as how brain pathways strengthen.",
        whyItWorks = "Your core belief about ability governs whether setbacks paralyze you or fuel smarter strategies.",
        actionSteps = listOf(
            "Catch the fixed inner voice (avoiding challenge, feeling threatened by peers' wins).",
            "Reframe difficulty as neural growth rather than a verdict on intelligence.",
            "Ask what specific strategy or coaching helps next."
        ),
        example = "After a low test score, a fixed thinker quits; a growth thinker diagnoses errors and seeks tutoring.",
        commonMistakes = "Assuming growth mindset means blind optimism without changing strategy.",
        quickExercise = "Reframe one recent setback strictly as strategy feedback.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("growth", "mindset", "learning"),
        source = MindsetSources.classic("Mindset", "Carol Dweck", "Ch 1-2")
    ),
    MindsetPrinciple(
        id = "cp_05",
        title = "Process Praise & 'Not Yet'",
        category = "Mindset",
        summary = "Praise strategy, focus, and persistence—not innate traits—and reframe misses as 'not yet' instead of failure.",
        whyItWorks = "Trait labels breed fragility when hard challenges hit; process praise builds lifelong resilience.",
        actionSteps = listOf(
            "Replace 'I'm smart/bad at this' with 'I practiced steadily / need a better technique.'",
            "Add '...yet' whenever you feel stuck on a tough skill.",
            "Use process-focused encouragement with teammates or family too."
        ),
        example = "In Carol Dweck's 2014 TED Talk, she noted a Chicago high school that replaced failing grades with “Not Yet,” giving students a clear path forward instead of shame.",
        commonMistakes = "Offering empty praise for effort when strategy isn't progressing.",
        quickExercise = "Rewrite three self-judgments today using process language and “not yet.”",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("growth", "not yet", "identity"),
        source = MindsetSources.classic("Mindset", "Carol Dweck", "Ch 7-8 & 2014 TED Talk")
    ),
    MindsetPrinciple(
        id = "cp_06",
        title = "Deep Work Rituals & Rhythmic Focus",
        category = "Deep Focus",
        summary = "Build a repeatable ritual—where you work, duration, rules, and support—to dive straight into distraction-free Deep Work.",
        whyItWorks = "Attention residue—the mental drag left behind even after a quick email or phone glance—breaks deep thinking; clear rituals remove startup friction.",
        actionSteps = listOf(
            "Choose a daily rhythmic slot (e.g., 60-90 minutes every morning).",
            "Define strict rules: phone in another room, single tab, clear shutdown cue.",
            "Track deep hours honestly like an athlete tracking distance."
        ),
        example = "Holding an unbroken 8:00-9:30 AM writing or study block daily before touching chats.",
        commonMistakes = "Trying to do deep work while glancing at notifications every 8 minutes.",
        quickExercise = "Define your personal Deep Work ritual with time, spot, and phone rule.",
        estimatedMinutes = 10,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("deep work", "focus", "ritual"),
        source = MindsetSources.classic("Deep Work", "Cal Newport", "Rule 1"),
        habitPrefill = HabitPrefill("complete 45 min deep work", "at 8:30 AM at a clear desk", "a deeply focused builder", "Phone in another room", "🧠")
    ),
    MindsetPrinciple(
        id = "cp_07",
        title = "Embrace Boredom & Cut Shallow Distractions",
        category = "Deep Focus",
        summary = "Train your mind to wait without reaching for a screen, and evaluate tools like a craftsperson instead of keeping every shiny app.",
        whyItWorks = "Resisting constant context-switching restores the neural stamina required for creative breakthroughs.",
        actionSteps = listOf(
            "Schedule internet blocks instead of living continuously connected.",
            "Practice productive meditation while walking—holding one tough problem gently in mind.",
            "Drop one distracting tool whose harms outweigh its benefits."
        ),
        example = "Leaving your phone in your pocket in every line and elevator for one week.",
        commonMistakes = "Allowing tiny 'just checking' breaks whenever work feels slightly uncomfortable.",
        quickExercise = "Go for a 20-minute walk today without your phone or headphones.",
        estimatedMinutes = 20,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("focus", "boredom", "discipline"),
        source = MindsetSources.classic("Deep Work", "Cal Newport", "Rules 2-4")
    ),
    MindsetPrinciple(
        id = "cp_08",
        title = "Be Proactive: Circle of Influence",
        category = "Effectiveness",
        summary = "Use the pause between trigger and reaction to focus on your Circle of Influence (things you can actually affect) rather than worrying inside your Circle of Concern (things outside your control).",
        whyItWorks = "Investing energy in things you can actually move builds confidence and expands your real influence.",
        actionSteps = listOf(
            "Catch reactive complaints ('I have to', 'They made me').",
            "List 3 things stressing you and circle what you directly control.",
            "Take one proactive action inside your Circle of Influence today."
        ),
        example = "Instead of venting all morning about traffic, leaving 10 minutes earlier or listening to an audiobook.",
        commonMistakes = "Confusing proactivity with aggression rather than calm responsibility.",
        quickExercise = "List 3 concerns and write 1 actionable step you control for each.",
        estimatedMinutes = 10,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("proactive", "responsibility", "covey"),
        source = MindsetSources.classic("The 7 Habits of Highly Effective People", "Stephen R. Covey", "Habit 1")
    ),
    MindsetPrinciple(
        id = "cp_09",
        title = "Begin With the End in Mind & Quadrant II",
        category = "Effectiveness",
        summary = "Write a short personal mission statement, then schedule Quadrant II habits (Important, Not Urgent) before daily crises steal your day.",
        whyItWorks = "Long-term health, relationships, and learning prevent Quadrant I crises (Urgent + Important) while crowding out trivial busywork.",
        actionSteps = listOf(
            "Draft a 1-2 sentence mission capturing who you want to be and contribute.",
            "Sort today's tasks into 4 Quadrants: I (Urgent + Important), II (Important, Not Urgent), III (Urgent, Not Important), IV (Neither).",
            "Lock Quadrant II blocks (exercise, planning, learning) onto your calendar first."
        ),
        example = "Blocking 30 minutes of planning and reading every morning before checking reactive emails.",
        commonMistakes = "Treating urgent pings from others as automatically important.",
        quickExercise = "Move one Quadrant II priority onto tomorrow's calendar before bed.",
        estimatedMinutes = 10,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("quadrant ii", "mission", "planning"),
        source = MindsetSources.classic("The 7 Habits of Highly Effective People", "Stephen R. Covey", "Habits 2-3")
    ),
    MindsetPrinciple(
        id = "cp_10",
        title = "Grit: Effort Counts Twice",
        category = "Perseverance",
        summary = "Grit marries passion and perseverance over years; Talent × Effort yields Skill, and Skill × Effort yields Achievement.",
        whyItWorks = "Sustained effort pays off twice—turning potential into ability and ability into meaningful outcomes.",
        actionSteps = listOf(
            "Pick one long-term north star goal that truly matters to you.",
            "Commit to the Hard Thing Rule: finish what you start before switching.",
            "Cultivate all four pillars: Interest, Deliberate Practice, Purpose, and Hope."
        ),
        example = "At the U.S. Military Academy at West Point, Angela Duckworth's Grit Scale predicted who finished grueling summer training better than baseline aptitude or fitness scores.",
        commonMistakes = "Mistaking initial excitement for grit or quitting during the middle plateau.",
        quickExercise = "Name your current Hard Thing and commit to one deliberate practice block.",
        estimatedMinutes = 10,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("grit", "perseverance", "effort"),
        source = MindsetSources.classic("Grit", "Angela Duckworth", "Ch 1-6")
    ),
    MindsetPrinciple(
        id = "cp_11",
        title = "Deliberate Practice Stretch",
        category = "Perseverance",
        summary = "Unlike autopilot repetition, deliberate practice pairs a specific stretch target with full concentration, immediate feedback, and refinement.",
        whyItWorks = "Targeted feedback breaks skill ceilings that casual repetition alone never touches.",
        actionSteps = listOf(
            "Choose one narrow weakness inside a skill you care about.",
            "Practice at 100% focus for 15-20 minutes with measurable feedback.",
            "Reflect immediately and adjust your next rep."
        ),
        example = "Spelling bee champions drilling tricky root patterns intentionally rather than reading randomly.",
        commonMistakes = "Putting in hours of comfortable autopilot reps without analyzing errors.",
        quickExercise = "Add one immediate feedback check to a skill habit this week.",
        estimatedMinutes = 15,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("deliberate practice", "mastery", "grit"),
        source = MindsetSources.classic("Grit", "Angela Duckworth", "Ch 6")
    ),
    MindsetPrinciple(
        id = "cp_12",
        title = "System 1 vs. System 2 Bias Check",
        category = "Decision Science",
        summary = "Fast, intuitive thinking (System 1) jumps to conclusions from limited facts—WYSIATI (“What You See Is All There Is”)—so pause to invite slower, analytical thinking (System 2) on big calls.",
        whyItWorks = "A 10-second pause surfaces base rates (how long similar tasks usually take), hidden costs, and the planning fallacy (our habit of underestimating time needed) before impulse commits you.",
        actionSteps = listOf(
            "Notice when a judgment feels instant and overly certain.",
            "Pause and ask what facts might be missing beyond what is right in front of you.",
            "Add buffer time to your first estimate on complex projects to beat optimistic deadlines."
        ),
        example = "Checking how long similar tasks actually took last week before promising a tight deadline on a new project.",
        commonMistakes = "Trusting gut overconfidence on statistical or long-term schedules.",
        quickExercise = "Re-evaluate one recent snap judgment using slow System 2 facts.",
        estimatedMinutes = 7,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("biases", "decisions", "mindset"),
        source = MindsetSources.classic("Thinking, Fast and Slow", "Daniel Kahneman", "Part 1-3")
    ),
    MindsetPrinciple(
        id = "cp_13",
        title = "Peak-End Habit Closing",
        category = "Decision Science",
        summary = "Your Remembering Self (the part of your mind that looks back and decides whether to repeat an experience) judges it mainly by its emotional peak and its ending—so finish every habit well.",
        whyItWorks = "Closing a tough workout or study block with a pleasant ritual biases your memory toward repeating it tomorrow.",
        actionSteps = listOf(
            "Avoid finishing hard habits in frustration or exhaustion.",
            "Design a deliberate positive ending: favorite stretch, tea, progress tick, quick pride note.",
            "Reflect briefly on the win right as you wrap up."
        ),
        example = "Ending a demanding study session with a relaxing 2-minute recap and green checkmark makes starting tomorrow inviting.",
        commonMistakes = "Stopping abruptly at burnout so the brain remembers the habit as pure misery.",
        quickExercise = "Add a 60-second satisfying close ritual to one tough habit today.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("peak-end", "reward", "motivation"),
        source = MindsetSources.classic("Thinking, Fast and Slow", "Daniel Kahneman", "Part 5")
    ),
    MindsetPrinciple(
        id = "cp_14",
        title = "Essentialism: Less, But Better",
        category = "Focus & Priorities",
        summary = "Separate the vital few from the trivial many, protect sleep as your top asset, and use graceful refusals with clear time buffers.",
        whyItWorks = "Concentrating effort on fewer, higher-value habits eliminates decision fatigue and unlocks deep momentum.",
        actionSteps = listOf(
            "Create space to explore and distinguish what truly matters.",
            "Eliminate non-essential commitments with a polite, clear 'no'.",
            "Execute smoothly by removing bottlenecks and building time buffers."
        ),
        example = "Saying 'no' to three medium side projects so your top health and creative routines thrive.",
        commonMistakes = "Treating busyness as a badge of honor while neglecting sleep and recovery.",
        quickExercise = "List 10 active tasks/commitments and circle only the 3 truly essential.",
        estimatedMinutes = 10,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("essentialism", "priorities", "systems"),
        source = MindsetSources.classic("Essentialism", "Greg McKeown", "Parts 1-4")
    ),
    MindsetPrinciple(
        id = "cp_15",
        title = "Compounding & Room for Error",
        category = "Behavior & Wealth",
        summary = "Consistency over long timelines multiplies wealth and skills—provided you keep a generous margin for error and pick reasonable plans.",
        whyItWorks = "Staying in the game beats brilliant short-term optimization that breaks on the first unexpected surprise.",
        actionSteps = listOf(
            "Automate saving or investing small amounts like a clockwork habit.",
            "Build time and money buffers so surprises never wipe out your streak.",
            "Choose a sustainable plan you can live with calmly for years."
        ),
        example = "Automating a steady 10–20% savings rate consistently outlasts risky 'all-in' streaks.",
        commonMistakes = "Optimizing spreadsheets down to zero margin where one bad week ruins the plan.",
        quickExercise = "Set up one small automated transfer or 15-minute daily schedule buffer.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("compounding", "margin", "consistency"),
        source = MindsetSources.classic("The Psychology of Money", "Morgan Housel", "Compounding & Room for Error")
    ),
    MindsetPrinciple(
        id = "cp_16",
        title = "Meaning Triad & Stimulus Space",
        category = "Purpose",
        summary = "Widely paired with Viktor Frankl's ideas on inner freedom, pausing between trigger and reaction lets you choose your response—anchored in meaning from creative work, love, or courage.",
        whyItWorks = "Having a resilient 'why' transforms routine effort and sustains composure when conditions turn difficult.",
        actionSteps = listOf(
            "Pause for 6 slow breaths whenever an intense emotional trigger hits.",
            "Choose a values-based response instead of an impulsive reaction.",
            "Connect daily routines to service, love, or purposeful craft."
        ),
        example = "Reminding yourself you train your body so you have energy to show up warmly for family.",
        commonMistakes = "Chasing happiness directly instead of building meaningful contributions.",
        quickExercise = "Practice the 6-breath pause three times today when triggered.",
        estimatedMinutes = 3,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("meaning", "purpose", "resilience"),
        source = MindsetSources.classic("Man's Search for Meaning", "Viktor Frankl", "Parts 1-2")
    ),
    MindsetPrinciple(
        id = "cp_17",
        title = "40% Rule, Cookie Jar & Mirror",
        category = "Resilience",
        summary = "Face reality honestly at the Accountability Mirror, draw strength from your mental “Cookie Jar” of past wins, and apply the 40% Rule—a motivational rule of thumb that urges to quit hit well before your true limit.",
        whyItWorks = "It proves that ordinary discomfort isn't a stop sign—recalling hard things you already finished unlocks steady extra effort (while still respecting real injury pain).",
        actionSteps = listOf(
            "Have a 2-minute honest check-in at the mirror naming what you've been avoiding.",
            "List 3 hard things you already survived in your mental Cookie Jar.",
            "When you want to stop early, stay for just 5% longer."
        ),
        example = "Recalling a tough past exam or 5 km run you finished when your legs feel heavy halfway through today's workout.",
        commonMistakes = "Pushing recklessly without rest, or tearing yourself down instead of being constructively honest.",
        quickExercise = "Write 3 proud past victories into a Cookie Jar list for tough days.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("resilience", "accountability", "grit"),
        source = MindsetSources.classic("Can't Hurt Me", "David Goggins", "40% Rule & Cookie Jar")
    ),
    MindsetPrinciple(
        id = "cp_18",
        title = "Momentum (Big Mo) & 100% Ownership",
        category = "Consistency",
        summary = "Small smart choices compounded consistently build Big Mo—unstoppable forward momentum—when backed by complete personal ownership.",
        whyItWorks = "Once a heavy flywheel gets spinning, keeping it moving takes far less push than starting from zero.",
        actionSteps = listOf(
            "Drop blaming circumstances or moods and own 100% of your daily choices.",
            "Push steadily through the quiet first 21-30 days without breaking the chain.",
            "Audit inputs: books, feeds, and close peers shaping your momentum."
        ),
        example = "Writing 500 words a day feels heavy on day 4, yet rolls smoothly by day 40.",
        commonMistakes = "Stopping right before Big Mo kicks in because week 2 felt unglamorous.",
        quickExercise = "Start a 7-day unbroken chain on one keystone habit today.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("momentum", "ownership", "consistency"),
        source = MindsetSources.classic("The Compound Effect", "Darren Hardy", "Ch 1-4")
    ),
    MindsetPrinciple(
        id = "cp_19",
        title = "Motivation 3.0: Autonomy, Mastery & Purpose",
        category = "Motivation",
        summary = "Replace rigid carrot-and-stick self-bribes with intrinsic Motivation 3.0 built on Autonomy (choice), Mastery (growth), and Purpose (why).",
        whyItWorks = "Creative and long-term habits thrive when you feel ownership over how you work and progress toward something larger.",
        actionSteps = listOf(
            "Add autonomy to your habit: let yourself choose the place, playlist, or method.",
            "Keep skill tracking visible to satisfy your mastery drive.",
            "Connect the habit to someone or something beyond yourself."
        ),
        example = "Software company Atlassian gave engineers 24-hour autonomous “FedEx Days” (later ShipIt Days) to deliver any chosen improvement overnight—regularly sparking product fixes that rigid top-down assignments missed.",
        commonMistakes = "Turning enjoyable creative habits into joyless checklists with zero flexibility.",
        quickExercise = "Rate one habit 1-5 on Autonomy, Mastery, and Purpose and boost the lowest.",
        estimatedMinutes = 7,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("autonomy", "mastery", "motivation"),
        source = MindsetSources.classic("Drive", "Daniel H. Pink", "Parts 2-3")
    ),
    MindsetPrinciple(
        id = "cp_20",
        title = "Make Your Bed First-Win Domino",
        category = "Discipline",
        summary = "Nail the first tiny task of the morning cleanly to set off a proud domino chain of discipline and composure all day.",
        whyItWorks = "Finishing something cleanly in the first minutes proves your reliability before distractions wake up.",
        actionSteps = listOf(
            "Make your bed neatly every morning before checking your phone.",
            "When an unfair setback hits—what U.S. Navy SEAL trainees call a “sugar cookie” day (randomly forced to roll wet in sand despite a spotless uniform)—accept it and keep moving.",
            "Lean on teammates when heavy tasks feel impossible solo."
        ),
        example = "U.S. Navy SEAL candidates learned that tiny daily order under pressure anchored calm focus during much harder missions.",
        commonMistakes = "Dismissing tiny morning order as pointless while chasing grand evening goals.",
        quickExercise = "Make your bed cleanly tomorrow in 2 minutes before touching any screen.",
        estimatedMinutes = 2,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("morning", "discipline", "momentum"),
        source = MindsetSources.classic("Make Your Bed", "William H. McRaven", "Lessons 1, 2 & 4"),
        habitPrefill = HabitPrefill("make my bed neatly", "immediately upon waking", "a disciplined person", "First win domino", "🛏️")
    ),
    MindsetPrinciple(
        id = "cp_21",
        title = "Choose Your Struggle & Do Something",
        category = "Values",
        summary = "True values aren't what rewards you daydream about—they are which daily struggles you gladly sign up for, sparked by taking action first.",
        whyItWorks = "Action triggers inspiration more reliably than waiting for mood, and honest trade-offs stop goal hopping.",
        actionSteps = listOf(
            "Ask what uncomfortable daily process any big goal genuinely demands.",
            "Separate fault (who caused it) from responsibility (who owns the response now).",
            "When stuck, run 5 minutes of the Do Something Principle (Action → Inspiration → Motivation)."
        ),
        example = "Wanting a calm, strong body means embracing the daily struggle of prep and training—not just the beach photo.",
        commonMistakes = "Chasing outcomes while resenting every step of the work required to reach them.",
        quickExercise = "Name the exact daily effort required for your top goal and commit to 5 minutes today.",
        estimatedMinutes = 7,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("values", "action", "responsibility"),
        source = MindsetSources.classic("The Subtle Art of Not Giving a F*ck", "Mark Manson", "Ch 4, 5 & 7")
    ),
    MindsetPrinciple(
        id = "cp_22",
        title = "Ikigai Venn, Flow & Hara Hachi Bu",
        category = "Purpose & Longevity",
        summary = "Blend Ikigai (a Japanese term meaning “reason for being”), gentle daily movement, eating to 80% full (Hara Hachi Bu), and a Moai (a lifelong circle of supportive friends).",
        whyItWorks = "Long, joyful consistency grows out of sustainable moderation and community rather than frantic sprints.",
        actionSteps = listOf(
            "Explore your 4 Ikigai circles: love, skill, world need, and livelihood.",
            "Eat slowly and pause at 80% full.",
            "Protect regular movement and genuine social connection (your own small support circle)."
        ),
        example = "Okinawan elders stay sharp and active for decades through gardening, walking, light meals, and lifelong small friend circles.",
        commonMistakes = "Treating Ikigai like a sudden lightning bolt instead of something discovered through doing.",
        quickExercise = "Fill 3 items in each of the 4 Ikigai circles and test one overlap.",
        estimatedMinutes = 12,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("ikigai", "flow", "longevity"),
        source = MindsetSources.classic("Ikigai", "Héctor García & Francesc Miralles", "Ch 1-4")
    ),
    MindsetPrinciple(
        id = "cp_23",
        title = "Defeat Resistance by Turning Pro",
        category = "Creative Discipline",
        summary = "Identify Resistance as the universal pull away from meaningful work, and defeat it by showing up on a steady professional schedule.",
        whyItWorks = "Amateurs negotiate with daily moods; professionals treat their focus block like an unbreakable appointment.",
        actionSteps = listOf(
            "Call out procrastination and self-doubt by name: Resistance.",
            "Set a fixed daily start time and place regardless of inspiration.",
            "Focus on the work itself rather than chasing status rankings or applause."
        ),
        example = "Sitting down at your desk at 8:00 AM every day whether brilliance or blankness shows up.",
        commonMistakes = "Waiting until conditions feel cozy or inspired before opening the blank page.",
        quickExercise = "Pick one daily appointment time to show up like a pro for 15 minutes.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("resistance", "professional", "discipline"),
        source = MindsetSources.classic("The War of Art", "Steven Pressfield", "Parts 1-2"),
        habitPrefill = HabitPrefill("show up at my desk", "at 8:00 AM daily", "a committed professional", "Beat Resistance", "💼")
    ),
    MindsetPrinciple(
        id = "cp_24",
        title = "Follow Personal Legend & Omens",
        category = "Purpose",
        summary = "Commit to your Personal Legend (your deepest life calling), pay attention to everyday feedback (“omens”), and stay steady through dry desert stretches.",
        whyItWorks = "Viewing difficult stretches as purposeful training keeps curiosity alive across slow middle chapters.",
        actionSteps = listOf(
            "Name the deep Personal Legend or calling you refuse to leave unlived.",
            "Watch daily feedback—what energizes you, blocks you, or recurs—to guide your next tweak.",
            "Keep moving forward when fear of failure whispers to turn back."
        ),
        example = "In Paulo Coelho's novel The Alchemist, the shepherd Santiago's long desert crossing wasn't a detour—it was the growth he needed to recognize his true treasure.",
        commonMistakes = "Chasing instant treasure while overlooking lessons embedded in today's steps.",
        quickExercise = "Write down your Personal Legend and one small omen or sign from this week.",
        estimatedMinutes = 8,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("purpose", "patience", "journey"),
        source = MindsetSources.classic("The Alchemist", "Paulo Coelho", "Personal Legend & Omens")
    ),
    MindsetPrinciple(
        id = "cp_25",
        title = "BRAVING Trust & Vulnerability",
        category = "Leadership & Trust",
        summary = "Build real trust pebble by pebble through BRAVING—Boundaries, Reliability, Accountability, Vault (keeping confidences), Integrity, Nonjudgment, and Generosity—and choose honesty over perfectionism.",
        whyItWorks = "Both self-trust and partner accountability thrive when promises are specific, honest, and shame-free.",
        actionSteps = listOf(
            "Turn 2 core values into concrete daily behaviors.",
            "Audit your weakest BRAVING pillar with a key friend or teammate.",
            "When you stumble, have an honest, open conversation about what happened and learn from it."
        ),
        example = "Like a marble jar filling one small kept promise at a time, reliability earns deep mutual trust.",
        commonMistakes = "Hiding behind perfectionism armor instead of owning small mistakes openly.",
        quickExercise = "Score yourself 1-5 on each BRAVING letter and pick one micro-promise to keep today.",
        estimatedMinutes = 10,
        difficulty = DifficultyLevel.INTERMEDIATE,
        tags = listOf("trust", "accountability", "courage"),
        source = MindsetSources.classic("Dare to Lead", "Brené Brown", "Parts 1-3")
    ),
    MindsetPrinciple(
        id = "cp_26",
        title = "Getting Things Done (GTD): Next Action",
        category = "Productivity",
        summary = "Empty mental clutter using Getting Things Done (GTD): Capture → Clarify → Organize → Reflect → Engage, always turning vague projects into one literal physical next step.",
        whyItWorks = "Open loops drain mental battery; defining the literal next physical move drops starting friction to nearly zero.",
        actionSteps = listOf(
            "Do a sweeping brain dump of every lingering task or idea.",
            "For each item, define the literal next physical action (do <2 min tasks immediately).",
            "Group actions by context and run a trusted Weekly Review."
        ),
        example = "Turning vague “Taxes” into “Download annual tax statement from portal” immediately unlocks progress.",
        commonMistakes = "Putting multi-step projects on a to-do list without identifying the very next physical step.",
        quickExercise = "Turn 3 stalled tasks into concrete next actions and add them to PebbleShift To-Do.",
        estimatedMinutes = 10,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("gtd", "clarity", "next action"),
        source = MindsetSources.classic("Getting Things Done", "David Allen", "Ch 2-5"),
        taskSuggestion = "Brain-dump open loops and define 3 concrete next actions"
    ),
    MindsetPrinciple(
        id = "cp_27",
        title = "The Four Agreements",
        category = "Inner Peace",
        summary = "Live by four clean agreements: Be Impeccable With Your Word, Don't Take Anything Personally, Don't Make Assumptions, and Always Do Your Best.",
        whyItWorks = "These four commitments quiet the noisy mental chatter (“mitote,” the competing voices in your head), ease harsh self-judgment, and sustain compassionate daily effort.",
        actionSteps = listOf(
            "Speak honestly and supportively to yourself and others.",
            "Remember others' reactions reflect their story, not your worth.",
            "Ask clear questions instead of guessing, and honor today's energy level."
        ),
        example = "Asking a calm clarifying question instead of stewing for hours over an ambiguous text message.",
        commonMistakes = "Turning 'Do your best' into harsh perfectionism—your best fluctuates with rest and health.",
        quickExercise = "Pick one of the Four Agreements to practice consciously for the next 7 days.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.BEGINNER,
        tags = listOf("agreements", "mindset", "compassion"),
        source = MindsetSources.classic("The Four Agreements", "Don Miguel Ruiz", "Agreements 1-4")
    ),
    MindsetPrinciple(
        id = "cp_28",
        title = "Cross-Book Habit Synthesis",
        category = "Habit Science",
        summary = "Combine James Clear's Four Laws with Charles Duhigg's keystone habits, Cal Newport's focus rituals, Carol Dweck's growth mindset, and David Allen's next actions for one cohesive system.",
        whyItWorks = "Each book illuminates one angle—cues, beliefs, focus, resilience, or meaning—and together they reinforce one cohesive loop.",
        actionSteps = listOf(
            "Start with a 2-minute gateway keystone habit (Atomic Habits + The Power of Habit).",
            "Protect it inside a Quadrant II (important, non-urgent) focus block (The 7 Habits + Deep Work).",
            "Review weekly with a Getting Things Done check-in and a growth mindset (GTD + Mindset)."
        ),
        example = "A 15-minute morning walk (keystone + time/place plan) powering an important, non-urgent focus block and a calm Sunday task review.",
        commonMistakes = "Collecting frameworks passively instead of picking one concrete tool to implement today.",
        quickExercise = "Pick one principle from this library and turn it into a PebbleShift habit or task now.",
        estimatedMinutes = 5,
        difficulty = DifficultyLevel.ALL,
        tags = listOf("synthesis", "systems", "four laws"),
        source = MindsetSources.original("Synthesized across Atomic Habits & 20 Classics")
    )
)

object MindsetPrinciplesData {
    val allPrinciples: List<MindsetPrinciple> by lazy {
        atomicPrinciples() + companionPrinciples()
    }
}
