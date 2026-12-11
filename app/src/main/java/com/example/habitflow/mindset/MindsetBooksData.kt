package com.example.habitflow.mindset

object MindsetBooksData {
    val atomicChapters: List<AtomicChapterSummary> by lazy {
        listOf(
            AtomicChapterSummary(
                id = "ah_intro",
                numberLabel = "Intro",
                title = "My Story",
                lawTag = "Foundation",
                pageRange = "",
                narrativeHook = "After a severe high school baseball injury, coma, and 8-month recovery, James Clear rebuilt himself at Denison University from the bottom of the roster to Academic All-American through small daily habits.",
                keyFrameworks = listOf(
                    "Small habits restore agency when life feels chaotic.",
                    "Confidence grows through repeated evidence rather than empty pep talks.",
                    "Core thesis: if changing habits feels hard, the problem isn't you—it's your system."
                ),
                takeaway = "Focus on building a dependable small system; years of modest steps build extraordinary change."
            ),
            AtomicChapterSummary(
                id = "ah_ch01",
                numberLabel = "Ch 1",
                title = "The Surprising Power of Atomic Habits",
                lawTag = "Fundamentals",
                pageRange = "",
                narrativeHook = "Dave Brailsford helped transform British Cycling after decades of modest Olympic and Tour de France results using hundreds of overlooked 1% improvements.",
                keyFrameworks = listOf(
                    "1% math: 1.01^365 = 37.78× improvement vs. 0.99^365 = 0.03 decline.",
                    "Plateau of Latent Potential & Valley of Disappointment (ice cube warming from -4°C to 0°C / 25–32°F, bamboo roots, 101st stonecutter blow).",
                    "Systems over goals: goals point direction, systems drive daily progress and prevent post-goal yo-yos."
                ),
                takeaway = "You do not rise to the level of your goals—you fall to the level of your systems."
            ),
            AtomicChapterSummary(
                id = "ah_ch02",
                numberLabel = "Ch 2",
                title = "How Your Habits Shape Your Identity",
                lawTag = "Fundamentals",
                pageRange = "",
                narrativeHook = "Lasting change runs deeper than chasing outcomes or swapping checklists—it transforms your beliefs about who you are.",
                keyFrameworks = listOf(
                    "Three Layers of Behavior Change: Outcomes (outer), Processes (middle), Identity (core).",
                    "Two-step identity shift: decide who you want to become, then prove it with small wins.",
                    "Every action casts a vote for your identity ('I am not a smoker' vs. 'I'm trying to quit')."
                ),
                takeaway = "True behavior change is identity change: ask who you want to become before what you want to achieve."
            ),
            AtomicChapterSummary(
                id = "ah_ch03",
                numberLabel = "Ch 3",
                title = "How to Build Better Habits in 4 Simple Steps",
                lawTag = "Fundamentals",
                pageRange = "",
                narrativeHook = "Building on Edward Thorndike's puzzle box and the Law of Effect, every habit runs through one timeless four-stage feedback loop.",
                keyFrameworks = listOf(
                    "Four Stages: Cue → Craving → Response → Reward (Problem phase + Solution phase).",
                    "Four Laws to build good habits: Obvious, Attractive, Easy, Satisfying.",
                    "Inversion to break bad habits: Invisible, Unattractive, Difficult, Unsatisfying."
                ),
                takeaway = "All habit design comes down to diagnosing and adjusting those four stages."
            ),
            AtomicChapterSummary(
                id = "ah_ch04",
                numberLabel = "Ch 4",
                title = "The Man Who Didn't Look Right",
                lawTag = "1st Law · Obvious",
                pageRange = "",
                narrativeHook = "A paramedic at a family gathering sensed instantly from subtle pale skin color that her father-in-law was suffering silent heart danger.",
                keyFrameworks = listOf(
                    "Automatic habits start with unconscious cue recognition.",
                    "Japanese rail Pointing-and-Calling cuts errors by up to 85% in safety tests by forcing conscious observation.",
                    "Habits Scorecard: audit daily actions and tag each +, -, or =."
                ),
                takeaway = "Awareness precedes behavior change—you can't redesign habits you don't notice."
            ),
            AtomicChapterSummary(
                id = "ah_ch05",
                numberLabel = "Ch 5",
                title = "The Best Way to Start a New Habit",
                lawTag = "1st Law · Obvious",
                pageRange = "",
                narrativeHook = "In a 248-person British exercise study, participants who specified exact timing and location followed through at 91% vs. 35–38% for motivation or control groups.",
                keyFrameworks = listOf(
                    "Implementation Intention: 'I will [BEHAVIOR] at [TIME] in [LOCATION].'",
                    "Habit Stacking: 'After [CURRENT HABIT], I will [NEW HABIT].'",
                    "Chain existing automatic anchors into smooth morning and evening sequences."
                ),
                takeaway = "Give every new habit a crystal-clear time, place, or existing routine cue."
            ),
            AtomicChapterSummary(
                id = "ah_ch06",
                numberLabel = "Ch 6",
                title = "Motivation Is Overrated; Environment Often Matters More",
                lawTag = "1st Law · Obvious",
                pageRange = "",
                narrativeHook = "At Massachusetts General Hospital's cafeteria, placing bottled water in baskets and fridges throughout the room lifted water purchases by 25.8% and cut soda by 11.4% without a word of persuasion.",
                keyFrameworks = listOf(
                    "Environment acts as an invisible hand (Kurt Lewin: Behavior = f(Person, Environment)).",
                    "Visual cues steer automatic attention; make healthy cues big and central.",
                    "One Space, One Use: dedicate beds strictly to sleep and desks strictly to focus."
                ),
                takeaway = "Stop relying on bursts of motivation—design surroundings so right choices sit right in front of you."
            ),
            AtomicChapterSummary(
                id = "ah_ch07",
                numberLabel = "Ch 7",
                title = "The Secret to Self-Control",
                lawTag = "1st Law · Inversion",
                pageRange = "",
                narrativeHook = "Follow-up research on returning Vietnam veterans found only about 5% of soldiers addicted abroad became re-addicted within one year (and ~12% within three years) once removed from war-zone triggers.",
                keyFrameworks = listOf(
                    "People with high self-control simply spend less time in tempting environments.",
                    "Inversion of 1st Law: Make unwanted cues invisible rather than resisting hourly.",
                    "Use one-time resets (delete apps, hide remotes, leave phones outside bedrooms)."
                ),
                takeaway = "Self-control works best as a short-term tool—for the long run, redesign your space to avoid triggers."
            ),
            AtomicChapterSummary(
                id = "ah_ch08",
                numberLabel = "Ch 8",
                title = "How to Make a Habit Irresistible",
                lawTag = "2nd Law · Attractive",
                pageRange = "",
                narrativeHook = "Niko Tinbergen's herring gull chicks pecked eagerly at bright red dots on cardboard beaks (and greylag geese retrieved oversized fake eggs), while Dublin student Ronan Byrne wired Netflix to play only while pedaling fast enough.",
                keyFrameworks = listOf(
                    "Dopamine surges in anticipation of reward—wanting drives action.",
                    "Supernormal stimuli highlight why modern lures work and how to make good habits appealing.",
                    "Temptation Bundling (Katy Milkman): Only do [WANT] while doing [NEED]."
                ),
                takeaway = "Upgrade the appeal of good habits and bundle enjoyable treats exclusively with necessary routines."
            ),
            AtomicChapterSummary(
                id = "ah_ch09",
                numberLabel = "Ch 9",
                title = "The Role of Family and Friends",
                lawTag = "2nd Law · Attractive",
                pageRange = "",
                narrativeHook = "László Polgár intentionally shaped an immersive family chess culture in 1965, raising three world-class players—including Grandmasters Susan and Judit Polgár.",
                keyFrameworks = listOf(
                    "We imitate three groups: the Close (family/friends), the Many (tribe norms), and the Powerful (high status).",
                    "Belonging often overrides individual willpower.",
                    "Join tribes where your desired behavior is ordinary and shared."
                ),
                takeaway = "To build habits that stick, join a community where those habits are completely normal."
            ),
            AtomicChapterSummary(
                id = "ah_ch10",
                numberLabel = "Ch 10",
                title = "How to Find and Fix the Causes of Your Bad Habits",
                lawTag = "2nd Law · Inversion",
                pageRange = "",
                narrativeHook = "Conversations in an Istanbul flat showed how smoking started for social belonging—and how Allen Carr's reframing method dissolved the urge to smoke by changing what it meant.",
                keyFrameworks = listOf(
                    "Every surface craving reflects deep underlying human motives (status, security, connection, energy).",
                    "Craving comes from the meaning assigned to a cue.",
                    "Reframe inner narrative: shift 'I have to' burdens into 'I get to' opportunities; highlight costs of bad habits."
                ),
                takeaway = "Change the story and meaning attached to a cue, and you transform the craving itself."
            ),
            AtomicChapterSummary(
                id = "ah_ch11",
                numberLabel = "Ch 11",
                title = "Walk Slowly, but Never Backward",
                lawTag = "3rd Law · Easy",
                pageRange = "",
                narrativeHook = "Photography professor Jerry Uelsmann found students graded on pure photo quantity created far better art than students obsessing over one perfect shot.",
                keyFrameworks = listOf(
                    "Motion (planning, reading, strategizing) feels safe yet delivers no outcome; Action produces mastery.",
                    "Habits wire based on repetition frequency, not elapsed calendar days.",
                    "Walk down the automaticity curve through consistent reps."
                ),
                takeaway = "Trade endless preparation for real reps—consistency precedes mastery."
            ),
            AtomicChapterSummary(
                id = "ah_ch12",
                numberLabel = "Ch 12",
                title = "The Law of Least Effort",
                lawTag = "3rd Law · Easy",
                pageRange = "",
                narrativeHook = "From Eurasian continental geography to Japanese 'addition by subtraction' manufacturing, systems flow where friction is lowest.",
                keyFrameworks = listOf(
                    "Reduce steps for good habits (lay out clothes, keep guitar in center room, prep breakfast).",
                    "Increase friction for bad habits (keep sweets high up, unplug TV, log out of feeds).",
                    "Prime your environment ahead of time during calm moments."
                ),
                takeaway = "Make good behaviors the path of least resistance and stack obstacles before bad ones."
            ),
            AtomicChapterSummary(
                id = "ah_ch13",
                numberLabel = "Ch 13",
                title = "How to Stop Procrastinating by Using the Two-Minute Rule",
                lawTag = "3rd Law · Easy",
                pageRange = "",
                narrativeHook = "Choreographer Twyla Tharp anchored decades of creative output on one simple morning cab ritual—the entry door to her routine.",
                keyFrameworks = listOf(
                    "Two-Minute Rule: scale every starting habit down under two minutes.",
                    "Decisive moments act as forks steering hours of downstream choices.",
                    "Habit shaping: standardize showing up before scaling duration."
                ),
                takeaway = "You cannot optimize a habit you haven't started—master showing up in two minutes."
            ),
            AtomicChapterSummary(
                id = "ah_ch14",
                numberLabel = "Ch 14",
                title = "How to Make Good Habits Inevitable and Bad Habits Impossible",
                lawTag = "3rd Law · Inversion",
                pageRange = "",
                narrativeHook = "In 1830, Victor Hugo locked away all his outdoor clothes except a shawl so staying inside finishing his novel became inevitable.",
                keyFrameworks = listOf(
                    "Commitment Devices (Ulysses Contracts): present decisions locking in future follow-through.",
                    "One-time choices (smaller plates, automatic savings, blocking software) pay off endlessly.",
                    "Automate environment defaults so future willpower barely lifts a finger."
                ),
                takeaway = "Use upfront locks and technology thoughtfully to make good habits automatic and bad ones inconvenient."
            ),
            AtomicChapterSummary(
                id = "ah_ch15",
                numberLabel = "Ch 15",
                title = "The Cardinal Rule of Behavior Change",
                lawTag = "4th Law · Satisfying",
                pageRange = "",
                narrativeHook = "In Karachi, Pakistan, giving families free rich-lathering, pleasant-scented soap (compared to control households without it) gave handwashing an immediate reward and sharply cut child illness.",
                keyFrameworks = listOf(
                    "Cardinal Rule: what is immediately rewarded is repeated; what is immediately punished is avoided.",
                    "Time-inconsistency mismatch: good habits pay off later; bad habits feel good right now.",
                    "Add clean immediate satisfaction to delayed-payoff routines."
                ),
                takeaway = "Give healthy daily routines a genuine immediate win so your brain votes to repeat them."
            ),
            AtomicChapterSummary(
                id = "ah_ch16",
                numberLabel = "Ch 16",
                title = "How to Stick with Good Habits Every Day",
                lawTag = "4th Law · Satisfying",
                pageRange = "",
                narrativeHook = "Young stockbroker Trent Dyrsmid moved 120 paper clips from jar to jar each morning—building a massive business one visual click at a time.",
                keyFrameworks = listOf(
                    "Visual Habit Tracking (paper clips, Seinfeld chains, PebbleShift streaks) stays obvious, attractive, and satisfying.",
                    "Never Miss Twice: one slip is an accident; two starts an unwanted pattern.",
                    "Measure honestly right after completing the habit."
                ),
                takeaway = "Keep visual streaks alive and recover instantly after any off day."
            ),
            AtomicChapterSummary(
                id = "ah_ch17",
                numberLabel = "Ch 17",
                title = "How an Accountability Partner Can Change Everything",
                lawTag = "4th Law · Inversion",
                pageRange = "",
                narrativeHook = "Nashville entrepreneur Bryan Harris paired his weight-loss and daily food-tracking pledge with immediate cash penalties witnessed by his wife and personal trainer.",
                keyFrameworks = listOf(
                    "Habit Contracts specify clear expectations plus immediate financial or social penalties.",
                    "We avoid letting trusted people down—making social accountability potent.",
                    "Immediate consequence counters procrastination instantly."
                ),
                takeaway = "Bring a trusted friend and tangible stakes into habits you keep putting off."
            ),
            AtomicChapterSummary(
                id = "ah_ch18",
                numberLabel = "Ch 18",
                title = "The Truth About Talent",
                lawTag = "Advanced Tactics",
                pageRange = "",
                narrativeHook = "Swimmer Michael Phelps and runner Hicham El Guerrouj dominated completely different events because each matched his exact physical blueprint.",
                keyFrameworks = listOf(
                    "Genes and Big Five personality traits (openness, conscientiousness, extroversion, agreeableness, emotional sensitivity) shape where progress feels natural.",
                    "Explore widely first, then double down where aptitude and curiosity intersect.",
                    "Pick a game built for your strengths."
                ),
                takeaway = "Choose habits and approaches matching how you're wired rather than fighting uphill battles."
            ),
            AtomicChapterSummary(
                id = "ah_ch19",
                numberLabel = "Ch 19",
                title = "The Goldilocks Rule: How to Stay Motivated in Life and Work",
                lawTag = "Advanced Tactics",
                pageRange = "",
                narrativeHook = "Comedian Steve Martin spent ten quiet years refining material at clubs—staying inside the sweet spot of challenge—before bursting onto the national stage.",
                keyFrameworks = listOf(
                    "Peak motivation thrives on tasks roughly 4% beyond current ability.",
                    "Flow needs just-manageable challenge, prompt feedback, and room for mastery.",
                    "Boredom—not failure—is the deadliest threat to long-term streaks."
                ),
                takeaway = "Keep routines alive through modest progressive stretch and clear feedback."
            ),
            AtomicChapterSummary(
                id = "ah_ch20",
                numberLabel = "Ch 20",
                title = "The Downside of Creating Good Habits",
                lawTag = "Advanced Tactics",
                pageRange = "",
                narrativeHook = "Chess masters and championship teams like Pat Riley's Lakers guard against automaticity by pairing habits with rigorous tracking and review.",
                keyFrameworks = listOf(
                    "Automatic habits free mental bandwidth yet quietly blind you to small repeating errors.",
                    "Habits + Deliberate Practice = Mastery.",
                    "Schedule periodic reflection and reviews to stay sharp."
                ),
                takeaway = "Automate fundamentals, then review deliberately so routines never calcify into drift."
            ),
            AtomicChapterSummary(
                id = "ah_conclusion",
                numberLabel = "End",
                title = "The Secret to Results That Last",
                lawTag = "Conclusion",
                pageRange = "",
                narrativeHook = "Success isn't a finish line to cross once—it is an endless system of gentle 1% improvements sustained across years.",
                keyFrameworks = listOf(
                    "Continue casting small daily identity votes.",
                    "Hold Annual Reviews and Integrity Checks to realign habits with values.",
                    "Stay process-oriented rather than chasing distant perfection."
                ),
                takeaway = "Keep refining small daily systems—tiny shifts compounded patiently never stop paying off."
            ),
            AtomicChapterSummary(
                id = "ah_appendix",
                numberLabel = "Bonus",
                title = "Little Lessons, Business & Parenting",
                lawTag = "Appendix",
                pageRange = "",
                narrativeHook = "Distilled psychological notes and practical guides translating the Four Laws to teams, products, and family life.",
                keyFrameworks = listOf(
                    "Awareness comes before desire; happiness lives between one fulfilled desire and the next.",
                    "Business: make helpful actions obvious, attractive, low-friction, and immediately rewarding.",
                    "Parenting: model calm routines and design supportive home spaces rather than nagging."
                ),
                takeaway = "Good habit architecture lifts individuals, teams, and families alike."
            )
        )
    }

    val companionBooks: List<CompanionBookSummary> by lazy {
        listOf(
            CompanionBookSummary(
                id = "book_01",
                rank = 1,
                title = "The Power of Habit",
                author = "Charles Duhigg",
                year = "2012",
                focusArea = "Habit Neuroscience & Loops",
                coreFramework = "Cue → Routine → Reward driven by anticipation craving; Golden Rule keeps cue/reward and swaps routine; Keystone habits trigger system-wide cascades.",
                keyChapters = listOf("Ch 1 Habit Loop (Basal Ganglia)", "Ch 2 Craving Brain (Pepsodent/Febreze)", "Ch 3 Golden Rule", "Ch 4 Keystone Habits (Alcoa)", "Ch 5 Willpower Habit"),
                atomicParallel = "Duhigg's Cue-Routine-Reward laid the foundation for Clear's 4-stage loop; Keystones mirror high-leverage identity votes.",
                topTakeaway = "Diagnose the exact craving behind any routine and protect one central keystone habit."
            ),
            CompanionBookSummary(
                id = "book_02",
                rank = 2,
                title = "Mindset",
                author = "Carol Dweck",
                year = "2006",
                focusArea = "Growth vs. Fixed Beliefs",
                coreFramework = "Fixed mindset guards looking smart and avoids failure; Growth mindset embraces challenge, strategy tweaks, 'Not Yet' framing, and process praise.",
                keyChapters = listOf("Ch 1-2 Fixed vs Growth", "Ch 4 Sports Champions", "Ch 5 Business Culture", "Ch 7 Process Praise", "Ch 8 Changing Mindsets"),
                atomicParallel = "Growth mindset fuels Identity-based habits ('I am a learner') and reframes plateaus without quitting.",
                topTakeaway = "Praise strategy and effort over labels, and reframe setbacks as 'not yet'."
            ),
            CompanionBookSummary(
                id = "book_03",
                rank = 3,
                title = "Deep Work",
                author = "Cal Newport",
                year = "2016",
                focusArea = "Unbroken Focus & Attention",
                coreFramework = "Distraction-free cognitively demanding work produces rare value; built via Focus Rituals, Boredom Training, quitting noisy tools, and draining shallows.",
                keyChapters = listOf("Part 1 Why Depth Is Valuable & Rare", "Rule 1 Work Deeply (Rituals)", "Rule 2 Embrace Boredom", "Rule 3 Quit Social Media", "Rule 4 Drain Shallows"),
                atomicParallel = "Deep rituals operationalize Make It Obvious & Easy while app cuts embody Make It Invisible.",
                topTakeaway = "Guard daily phone-free focus blocks and rebuild your ability to tolerate quiet."
            ),
            CompanionBookSummary(
                id = "book_04",
                rank = 4,
                title = "The 7 Habits of Highly Effective People",
                author = "Stephen R. Covey",
                year = "1989",
                focusArea = "Principle-Centered Effectiveness",
                coreFramework = "Private Victory (Be Proactive, Begin with End in Mind, Put First Things First in Quadrant II) + Public Victory + Sharpen the Saw renewal.",
                keyChapters = listOf("Habit 1 Be Proactive", "Habit 2 End in Mind", "Habit 3 Quadrant II", "Habit 4-6 Win/Win, Listen, Synergize", "Habit 7 Sharpen Saw"),
                atomicParallel = "Proactive stimulus-response choice pairs with Identity; Quadrant II aligns with Systems over urgency.",
                topTakeaway = "Schedule important non-urgent habits first before daily fires capture your day."
            ),
            CompanionBookSummary(
                id = "book_05",
                rank = 5,
                title = "Grit",
                author = "Angela Duckworth",
                year = "2016",
                focusArea = "Passion + Perseverance",
                coreFramework = "Talent × Effort = Skill, Skill × Effort = Achievement; sustained Interest, Practice, Purpose, and Hope plus the Hard Thing Rule.",
                keyChapters = listOf("Ch 2-3 Effort Counts Twice", "Ch 4 Grit Scale", "Ch 6 Interest", "Ch 7 Practice", "Ch 8-9 Purpose & Hope"),
                atomicParallel = "Mirrors Plateau patience, Goldilocks deliberate stretch, and Talent vs. consistency balance.",
                topTakeaway = "Effort counts twice—commit long-term and pair practice with immediate feedback."
            ),
            CompanionBookSummary(
                id = "book_06",
                rank = 6,
                title = "Thinking, Fast and Slow",
                author = "Daniel Kahneman",
                year = "2011",
                focusArea = "Decision Biases & Heuristics",
                coreFramework = "Fast intuitive System 1 vs. slow rational System 2; WYSIATI (“What You See Is All There Is”), Anchoring, Planning Fallacy, Loss Aversion, and Peak-End Remembering Self.",
                keyChapters = listOf("Part 1 Two Systems", "Part 2 Biases & WYSIATI", "Part 3 Overconfidence", "Part 4 Prospect Theory & Loss Aversion", "Part 5 Experiencing vs Remembering"),
                atomicParallel = "Explains immediate reward bias (Cardinal Rule) and shows why Peak-End habit finishes lock in tomorrow's repeat.",
                topTakeaway = "Pause fast System 1 urges and design upbeat finishes so habits feel rewarding."
            ),
            CompanionBookSummary(
                id = "book_07",
                rank = 7,
                title = "Essentialism",
                author = "Greg McKeown",
                year = "2014",
                focusArea = "Disciplined Pursuit of Less",
                coreFramework = "Less, but better: Explore the vital few, eliminate trivial noise with graceful refusals, and execute by removing friction and building buffers.",
                keyChapters = listOf("Part 1 Essence & Trade-offs", "Part 2 Explore & Protect Sleep", "Part 3 Eliminate & Limits", "Part 4 Subtract & Buffer"),
                atomicParallel = "Pairs cleanly with Law of Least Effort, reducing distractions, and safeguarding energy.",
                topTakeaway = "If you don't prioritize your day, someone else will—protect your vital few."
            ),
            CompanionBookSummary(
                id = "book_08",
                rank = 8,
                title = "The Psychology of Money",
                author = "Morgan Housel",
                year = "2020",
                focusArea = "Behavioral Finance & Margin",
                coreFramework = "Consistency beats genius over long compounding horizons; keep generous room for error and pick reasonable plans you won't abandon.",
                keyChapters = listOf("No One's Crazy", "Confounding Compounding", "Freedom & Control of Time", "Room for Error", "Reasonable > Rational"),
                atomicParallel = "Echoes 1% compounding, Never Miss Twice buffers, and lifelong sustainable pacing.",
                topTakeaway = "Choose calm, sustainable habits with margin rather than brittle perfection."
            ),
            CompanionBookSummary(
                id = "book_09",
                rank = 9,
                title = "Man's Search for Meaning",
                author = "Viktor Frankl",
                year = "1946",
                focusArea = "Purpose & Inner Freedom",
                coreFramework = "Popularized alongside Frankl's ideas, inner freedom lets you choose your attitude between trigger and response; meaning grows through creative work, loving connection, and courageous endurance.",
                keyChapters = listOf("Part 1 Experiences in Concentration Camp", "Part 2 Logotherapy in a Nutshell", "Stimulus-Space-Response", "Will to Meaning"),
                atomicParallel = "Deepens Reframing (meaning assigned to cues) and gives hard habits unshakable 'why'.",
                topTakeaway = "Anchor tough habits in a clear personal 'why' and claim the pause before reacting."
            ),
            CompanionBookSummary(
                id = "book_10",
                rank = 10,
                title = "Can't Hurt Me",
                author = "David Goggins",
                year = "2018",
                focusArea = "Mental Toughness & Honesty",
                coreFramework = "Accountability Mirror radical honesty, Cookie Jar recall of conquered wins, and 40% Rule pushing calmly past early mental quit signals.",
                keyChapters = listOf("Accountability Mirror", "40% Rule", "Cookie Jar", "Callousing the Mind", "Scheduling Discipline"),
                atomicParallel = "Supercharges self-accountability and reinforces pushing past early Plateau discomfort.",
                topTakeaway = "Meet excuses honestly, recall past wins from your Cookie Jar, and do 5% more."
            ),
            CompanionBookSummary(
                id = "book_11",
                rank = 11,
                title = "The Compound Effect",
                author = "Darren Hardy",
                year = "2010",
                focusArea = "Consistency & Momentum",
                coreFramework = "Small smart choices + consistency + time = radical results; capture Big Mo through 100% ownership and cleaner daily inputs.",
                keyChapters = listOf("Compound Effect in Action", "Choices & 100% Responsibility", "Habits", "Momentum (Big Mo)", "Influences & Inputs"),
                atomicParallel = "Closely mirrors Clear's 1% math, streak chains, and environment/input curation.",
                topTakeaway = "Guard unbroken daily reps until momentum begins carrying you."
            ),
            CompanionBookSummary(
                id = "book_12",
                rank = 12,
                title = "Drive",
                author = "Daniel H. Pink",
                year = "2009",
                focusArea = "Intrinsic Motivation 3.0",
                coreFramework = "Intrinsic drive thrives on Autonomy (task/time/team/technique), Mastery (an asymptote—something you approach without ever finishing), and Purpose over carrots and sticks.",
                keyChapters = listOf("Part 1 Rise of Motivation 3.0", "Autonomy", "Mastery", "Purpose", "Part 3 Toolkit & 24-Hour FedEx Days"),
                atomicParallel = "Strengthens Law 2 (Make It Attractive) and Goldilocks flow mastery.",
                topTakeaway = "Give yourself choice, measurable craft progress, and a larger purpose."
            ),
            CompanionBookSummary(
                id = "book_13",
                rank = 13,
                title = "Make Your Bed",
                author = "William H. McRaven",
                year = "2017",
                focusArea = "Micro-Win Discipline",
                coreFramework = "Start every morning by completing one tidy task cleanly to set off a disciplined domino chain, and stay steady through unfair setbacks.",
                keyChapters = listOf("Lesson 1 Make Your Bed", "Lesson 2 Can't Do It Alone", "Lesson 4-5 Sugar Cookie & Circus", "Lesson 10 Never Quit"),
                atomicParallel = "Embodies the 2-Minute Gateway habit, morning stacking, and resilient recovery.",
                topTakeaway = "Win the first two minutes of the morning cleanly before checking notifications."
            ),
            CompanionBookSummary(
                id = "book_14",
                rank = 14,
                title = "The Subtle Art of Not Giving a F*ck",
                author = "Mark Manson",
                year = "2016",
                focusArea = "Values & Chosen Struggle",
                coreFramework = "Choose which daily struggle you willingly embrace; own response regardless of fault; act first via the Do Something Principle.",
                keyChapters = listOf("Ch 1 Don't Try", "Ch 4 Values & Chosen Struggle", "Ch 5 Responsibility vs. Fault", "Ch 7 Failure & Do Something", "Ch 8 Saying No"),
                atomicParallel = "Pairs directly with Identity clarity and Action over endless planning.",
                topTakeaway = "Pick habits whose daily sweat matches your true values, and take 5-minute action first."
            ),
            CompanionBookSummary(
                id = "book_15",
                rank = 15,
                title = "Ikigai",
                author = "Héctor García & Francesc Miralles",
                year = "2016",
                focusArea = "Purpose, Flow & Longevity",
                coreFramework = "Intersect what you love, do well, use to help others, and can earn a living from; cultivate flow, Hara Hachi Bu (80% full), gentle movement, and Moai friendship.",
                keyChapters = listOf("Ch 1 Ikigai: Staying Young", "Ch 3 From Logotherapy to Ikigai", "Ch 4 Find Flow in Everything", "Ch 5 Masters of Longevity", "Ch 6-8 Okinawan Habits & Diet", "Ch 9 Resilience & Wabi-Sabi"),
                atomicParallel = "Unites Goldilocks flow, sustainable pacing, and Tribe belonging into joyful longevity.",
                topTakeaway = "Weave calm purpose, moderate rhythms, and close friends into daily life."
            ),
            CompanionBookSummary(
                id = "book_16",
                rank = 16,
                title = "The War of Art",
                author = "Steven Pressfield",
                year = "2002",
                focusArea = "Overcoming Resistance",
                coreFramework = "Name Resistance as the universal pull toward procrastination; defeat it by turning Professional—showing up daily on schedule regardless of mood.",
                keyChapters = listOf("Part 1 Defining Resistance", "Part 2 Turning Pro", "Part 3 Territory vs Hierarchy"),
                atomicParallel = "Turns Two-Minute showing up into a proud daily professional identity.",
                topTakeaway = "Spot excuses as Resistance and honor your daily appointment like a pro."
            ),
            CompanionBookSummary(
                id = "book_17",
                rank = 17,
                title = "The Alchemist",
                author = "Paulo Coelho",
                year = "1988",
                focusArea = "Calling & Patience in Journey",
                coreFramework = "Pursue your Personal Legend past early fear, read subtle daily omens (feedback), and recognize the journey shapes who you become.",
                keyChapters = listOf("Personal Legend", "Beginner's Luck", "Desert Tests & Omens", "Maktub & Return"),
                atomicParallel = "Gives narrative resonance to staying patient through Clear's Valley of Disappointment.",
                topTakeaway = "Notice feedback omens along slow plateaus—the journey itself is the training."
            ),
            CompanionBookSummary(
                id = "book_18",
                rank = 18,
                title = "Dare to Lead",
                author = "Brené Brown",
                year = "2018",
                focusArea = "Courage & BRAVING Trust",
                coreFramework = "Vulnerability fuels courage; turn core values into daily behaviors; build trust in tiny moments via BRAVING (Boundaries, Reliability, Accountability, Vault/confidentiality, Integrity, Nonjudgment, Generosity).",
                keyChapters = listOf("Rumbling with Vulnerability", "Living Into Values", "BRAVING Trust", "Learning to Rise"),
                atomicParallel = "Strengthens Accountability Partners and compassionate self-reflection after slips.",
                topTakeaway = "Trust with yourself and partners grows one reliable micro-promise at a time."
            ),
            CompanionBookSummary(
                id = "book_19",
                rank = 19,
                title = "Getting Things Done",
                author = "David Allen",
                year = "2001",
                focusArea = "Stress-Free Execution",
                coreFramework = "Capture every open loop, clarify concrete Next Actions (do <2-min items immediately), organize by context, and guard a Weekly Review.",
                keyChapters = listOf("Capture", "Clarify & 2-Minute Rule", "Organize Contexts", "Reflect (Weekly Review)", "Engage"),
                atomicParallel = "Shares the Two-Minute Rule, cuts friction via next physical steps, and echoes Ch 20 weekly reviews.",
                topTakeaway = "Get open loops out of your head and define the very next physical action."
            ),
            CompanionBookSummary(
                id = "book_20",
                rank = 20,
                title = "The Four Agreements",
                author = "Don Miguel Ruiz",
                year = "1997",
                focusArea = "Inner Clarity & Agreements",
                coreFramework = "Four daily agreements: Be Impeccable with Your Word, Don't Take Anything Personally, Don't Make Assumptions, Always Do Your Best.",
                keyChapters = listOf("Agreement 1 Impeccable Word", "Agreement 2 Don't Take Personally", "Agreement 3 No Assumptions", "Agreement 4 Always Do Your Best"),
                atomicParallel = "Supports compassionate Never Miss Twice recovery and clean Identity self-talk.",
                topTakeaway = "Honor today's honest energy without harsh perfectionism, and speak kindly to yourself."
            )
        )
    }
}
