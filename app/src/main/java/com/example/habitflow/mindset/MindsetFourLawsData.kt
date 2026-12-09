package com.example.habitflow.mindset

import androidx.compose.runtime.Immutable

@Immutable
data class CheatSheetRow(
    val lawNumber: String,
    val buildGoodTitle: String,
    val buildGoodSummary: String,
    val breakBadTitle: String,
    val breakBadSummary: String
)

object MindsetFourLawsData {
    val cheatSheetRows = listOf(
        CheatSheetRow(
            lawNumber = "1st Law (Cue)",
            buildGoodTitle = "Make It Obvious",
            buildGoodSummary = "Scorecard, implementation intention, habit stacking, visible cues.",
            breakBadTitle = "Make It Invisible",
            breakBadSummary = "Reduce exposure and remove tempting triggers from sight."
        ),
        CheatSheetRow(
            lawNumber = "2nd Law (Craving)",
            buildGoodTitle = "Make It Attractive",
            buildGoodSummary = "Temptation bundling, supernormal appeal, supportive tribe, 'get to' reframe.",
            breakBadTitle = "Make It Unattractive",
            breakBadSummary = "Reframe mindset by highlighting the immediate downsides of giving in."
        ),
        CheatSheetRow(
            lawNumber = "3rd Law (Response)",
            buildGoodTitle = "Make It Easy",
            buildGoodSummary = "Reduce friction, prime environment, 2-minute rule, decisive moments.",
            breakBadTitle = "Make It Difficult",
            breakBadSummary = "Increase friction steps and lock in one-time commitment devices."
        ),
        CheatSheetRow(
            lawNumber = "4th Law (Reward)",
            buildGoodTitle = "Make It Satisfying",
            buildGoodSummary = "Immediate small reward, visual habit tracking, never miss twice.",
            breakBadTitle = "Make It Unsatisfying",
            breakBadSummary = "Accountability partner, habit contract with immediate penalty."
        )
    )

    val laws: List<FourLawModule> by lazy {
        listOf(
            FourLawModule(
                id = "law_01",
                number = 1,
                title = "Make It Obvious",
                stageName = "Stage 1 · Cue",
                inversionTitle = "Inversion: Make It Invisible",
                corePrinciple = "Behavior begins with a cue. Your brain scans the environment continuously—without a clear cue, no habit fires.",
                strategies = listOf(
                    LawStrategy("Habits Scorecard", "Audit your day chronologically and tag behaviors + (good), - (bad), or = (neutral) using Pointing-and-Calling awareness.", "Ch 4, PDF p. 52-58"),
                    LawStrategy("Implementation Intention", "Write 'I will [BEHAVIOR] at [TIME] in [LOCATION]' so time and place trigger action automatically (91% study follow-through).", "Ch 5, PDF p. 59-63"),
                    LawStrategy("Habit Stacking", "Chain onto an existing routine: 'After [CURRENT HABIT], I will [NEW HABIT].' Build seamless morning or evening flows.", "Ch 5, PDF p. 63-67"),
                    LawStrategy("Environment Design", "Place visual cues right in your line of sight and keep one physical space dedicated to one purpose.", "Ch 6, PDF p. 68-76"),
                    LawStrategy("Make It Invisible (Inversion)", "Self-control is an avoidance strategy—remove distractions from view instead of testing daily willpower.", "Ch 7, PDF p. 77-82")
                ),
                buildGoodSteps = listOf(
                    "Audit your current routine with a quick Scorecard to spot hidden triggers.",
                    "Write your Implementation Intention: 'I will read 1 page at 8:00 PM in my living room chair.'",
                    "Link it with a Habit Stack: 'After I finish dinner, I will place my book on my pillow.'",
                    "Design your space: keep the book visibly on your pillow and charge your phone in the kitchen.",
                    "Test for 7 days and adjust cue visibility until starting feels automatic."
                ),
                breakBadSteps = listOf(
                    "Identify exact cues sparking the bad habit (time, location, kitchen light, stress, phone on couch).",
                    "Make cues invisible: don't buy trigger snacks, move leftovers high out of sight, log out of distracting apps.",
                    "Swap contexts or establish a clear closing cue (brush teeth right after dinner to close the kitchen)."
                ),
                goodExample = "Keeping a guitar on a stand in the center of your living room rather than zipped inside a closet triples daily practice.",
                badExample = "To watch less late-night TV, store the remote in a drawer, log out of streaming, and place a book on the coffee table.",
                commonMistakes = listOf(
                    "Leaving time and location vague ('sometime tomorrow').",
                    "Stacking a rare habit onto a daily anchor or vice versa.",
                    "Relying on memory instead of visual environment triggers.",
                    "Keeping bad cues sitting on your desk while trying to 'be strong'."
                ),
                checklist = listOf(
                    "I can spot my cue instantly without thinking",
                    "I wrote a specific Implementation Intention (Time + Place)",
                    "I defined an 'After [Current], I will [New]' Habit Stack",
                    "My environment puts good cues in plain sight and hides bad ones",
                    "My spaces respect One Space, One Purpose",
                    "I ran a Pointing-and-Calling Habits Scorecard"
                ),
                bookCrossReferences = listOf(
                    LawCrossBookRow("The Power of Habit", "Charles Duhigg", "Diagnose Cue (time, place, mood, people, preceding action) and anchor Keystone habits."),
                    LawCrossBookRow("Getting Things Done", "David Allen", "Capture every open loop into an external inbox so nothing hides silently in your head."),
                    LawCrossBookRow("Deep Work", "Cal Newport", "Set clear ritual boundaries: where you focus, how long, and strict distraction bans."),
                    LawCrossBookRow("The 7 Habits", "Stephen R. Covey", "Begin with the end in mind—a written mission makes daily priorities unmistakable."),
                    LawCrossBookRow("Mindset", "Carol Dweck", "Catch fixed-mindset trigger voices the moment challenge appears."),
                    LawCrossBookRow("Essentialism", "Greg McKeown", "Separate the vital few visibly from trivial noise."),
                    LawCrossBookRow("Can't Hurt Me", "David Goggins", "Use the Accountability Mirror so truth stays unmistakably visible."),
                    LawCrossBookRow("The War of Art", "Steven Pressfield", "Recognize Resistance cues immediately as signals of important work."),
                    LawCrossBookRow("The Four Agreements", "Don Miguel Ruiz", "Notice automatic conditioning ('mitote') and speech habits clearly.")
                ),
                source = MindsetSources.atomicHabits("1st Law · Ch 4-7", "PDF p. 51-82"),
                habitPrefill = HabitPrefill("read 1 page", "after brushing my teeth at 9:30 PM by my bed", "a daily reader", "Book placed on pillow", "📖")
            ),
            FourLawModule(
                id = "law_02",
                number = 2,
                title = "Make It Attractive",
                stageName = "Stage 2 · Craving",
                inversionTitle = "Inversion: Make It Unattractive",
                corePrinciple = "Craving is the motivational engine—dopamine rises in anticipation of a rewarding state change. The more attractive the expectation, the stronger the pull.",
                strategies = listOf(
                    LawStrategy("Temptation Bundling", "Pair a habit you NEED with an activity you WANT: 'Only enjoy [WANT] while doing [NEED].'", "Ch 8, PDF p. 88-90"),
                    LawStrategy("Supernormal Stimuli", "Upgrade the sensory appeal of your habit setup so dopamine anticipation welcomes you before starting.", "Ch 8, PDF p. 84-88"),
                    LawStrategy("Supportive Tribe", "Join groups where your desired habit is standard culture—we imitate the close, the many, and the powerful.", "Ch 9, PDF p. 93-102"),
                    LawStrategy("Mindset Reframing", "Rewrite 'I have to' burdens into 'I get to' opportunities by tying cues to positive personal motives.", "Ch 10, PDF p. 103-112"),
                    LawStrategy("Make It Unattractive (Inversion)", "Spot the underlying craving behind a bad habit and vividly spotlight the true downsides of giving in.", "Ch 10, PDF p. 105-110")
                ),
                buildGoodSteps = listOf(
                    "List enjoyable wants (podcasts, favorite shows, good coffee) and pair one exclusively with a needed habit.",
                    "Upgrade the sensory feel of your workspace, workout gear, or reading corner.",
                    "Connect with a group, buddy, or online circle where this behavior is normal and celebrated.",
                    "Reframe inner talk from 'I have to do this' to 'I get to build energy and skill.'"
                ),
                breakBadSteps = listOf(
                    "Expose the real hidden costs of the unwanted habit (energy crash, wasted hours, financial drain).",
                    "Unbundle tempting pairings (e.g., separate morning coffee from endless news scrolling).",
                    "Spend time in spaces and circles that clash with the bad habit and support your new identity."
                ),
                goodExample = "Only watching your favorite series while pedaling on a stationary bike or stretching after work.",
                badExample = "Making impulsive late-night shopping unattractive by checking your monthly savings progress right before opening any store tab.",
                commonMistakes = listOf(
                    "Enjoying the bundled 'want' even when skipping the needed habit.",
                    "Trying to out-willpower a social circle that treats unhealthy routines as normal.",
                    "Focusing purely on aesthetic upgrades while leaving friction high."
                ),
                checklist = listOf(
                    "I have a strict, enjoyable Temptation Bundle paired",
                    "My habit ritual looks and feels inviting to begin",
                    "I'm connected to a peer or tribe supporting this habit",
                    "I reframed 'I have to' into 'I get to' benefits",
                    "Unwanted habits have their true costs highlighted",
                    "I feel genuine anticipation before starting"
                ),
                bookCrossReferences = listOf(
                    LawCrossBookRow("Drive", "Daniel H. Pink", "Harness intrinsic Autonomy, Mastery, and Purpose instead of hollow external bribes."),
                    LawCrossBookRow("Ikigai", "García & Miralles", "Connect routines to joy, personal craft, and uplifting Moai community."),
                    LawCrossBookRow("The Subtle Art", "Mark Manson", "Choose a worthy struggle whose daily work reflects your real values."),
                    LawCrossBookRow("Grit", "Angela Duckworth", "Cultivate genuine personal interest and transcendent purpose."),
                    LawCrossBookRow("Mindset", "Carol Dweck", "Praise growth, curiosity, and smart strategies to make effort rewarding."),
                    LawCrossBookRow("Man's Search for Meaning", "Viktor Frankl", "Anchor endurance in deep personal meaning—knowing 'why' transforms 'how'."),
                    LawCrossBookRow("Thinking, Fast & Slow", "Daniel Kahneman", "Frame habits using loss aversion and vivid narrative rewards."),
                    LawCrossBookRow("Dare to Lead", "Brené Brown", "Bring authentic courage and connection into shared accountability."),
                    LawCrossBookRow("The Alchemist", "Paulo Coelho", "Follow your Personal Legend so commitment awakens energy.")
                ),
                source = MindsetSources.atomicHabits("2nd Law · Ch 8-10", "PDF p. 83-112"),
                habitPrefill = HabitPrefill("walk while listening to favorite podcast", "at 5:30 PM around the block", "someone who enjoys movement", "Temptation bundle", "🎧")
            ),
            FourLawModule(
                id = "law_03",
                number = 3,
                title = "Make It Easy",
                stageName = "Stage 3 · Response",
                inversionTitle = "Inversion: Make It Difficult",
                corePrinciple = "Human behavior follows the Law of Least Effort. Standardize showing up through low friction and a sub-two-minute gateway before optimizing intensity.",
                strategies = listOf(
                    LawStrategy("Reps Over Planning", "Focus on action repetitions rather than motion/planning; frequency wires automaticity faster than theoretical perfection.", "Ch 11, PDF p. 113-122"),
                    LawStrategy("Reduce Friction", "Trim steps down to <=3 by prepping gear and resetting your space the night before.", "Ch 12, PDF p. 123-133"),
                    LawStrategy("Two-Minute Gateway Rule", "Shrink any starting habit under 2 minutes ('read 1 page', 'lace running shoes') so starting feels effortless.", "Ch 13, PDF p. 134-142"),
                    LawStrategy("Design Decisive Moments", "Script fork-in-the-road choices (after work, after dinner) so good routines cascade naturally.", "Ch 13, PDF p. 137-140"),
                    LawStrategy("Commitment Devices (Inversion)", "Lock in future wins and add friction to bad habits via upfront one-time moves (app blockers, smaller plates).", "Ch 14, PDF p. 143-150")
                ),
                buildGoodSteps = listOf(
                    "Shrink the starting bar to a genuine 2-minute gateway you can execute even tired.",
                    "Count setup steps and remove at least two tonight (lay out clothes, prep water, leave notes open).",
                    "Focus on daily show-up reps for 2 weeks before increasing time or difficulty.",
                    "Put a one-time environmental lock in place so tomorrow's right decision takes zero willpower."
                ),
                breakBadSteps = listOf(
                    "Count steps to your unwanted habit and intentionally push it to 5+ steps away.",
                    "Put your phone charger outside the bedroom, switch to grayscale, or unplug the TV after use.",
                    "Install an app blocker or commit upfront so impulsive backtracking is inconvenient."
                ),
                goodExample = "Laying workout clothes and shoes out before sleep so morning exercise starts with 1 easy step—lacing up and stepping out.",
                badExample = "Victor Hugo locking away his formal clothes so staying at his desk writing became the easiest remaining choice.",
                commonMistakes = listOf(
                    "Starting with an exhausting 60-minute daily plan that collapses on busy days.",
                    "Mistaking planning and buying gear ('motion') for actual habit reps ('action').",
                    "Never scaling up gently once the 2-minute gateway becomes effortless.",
                    "Using weak locks that can be dismissed in one second."
                ),
                checklist = listOf(
                    "My habit has a crystal-clear <=2-minute gateway version",
                    "Starting takes 3 steps or fewer",
                    "Bad habits require 5+ friction steps",
                    "Environment is primed the night before",
                    "One-time commitment devices lock in key temptations",
                    "Daily decisive moments have pre-set defaults"
                ),
                bookCrossReferences = listOf(
                    LawCrossBookRow("Getting Things Done", "David Allen", "Define the literal Next Action and clear <2-minute tasks immediately."),
                    LawCrossBookRow("Make Your Bed", "William H. McRaven", "Win the first 2-minute task of the day to kick off a clean domino chain."),
                    LawCrossBookRow("Essentialism", "Greg McKeown", "Subtract bottlenecks and build simple buffers around top priorities."),
                    LawCrossBookRow("Deep Work", "Cal Newport", "Eliminate shallow drains and start deep blocks with a tight checklist."),
                    LawCrossBookRow("The Psychology of Money", "Morgan Housel", "Automate reasonable habits that survive real-world stress."),
                    LawCrossBookRow("The War of Art", "Steven Pressfield", "Show up on a fixed pro schedule regardless of daily mood."),
                    LawCrossBookRow("The Compound Effect", "Darren Hardy", "Keep daily steps simple and consistent until Big Mo takes over."),
                    LawCrossBookRow("The Power of Habit", "Charles Duhigg", "Substitute an easier, healthier routine between the old cue and reward."),
                    LawCrossBookRow("The Four Agreements", "Don Miguel Ruiz", "Honor today's energy with your honest best rather than rigid perfection.")
                ),
                source = MindsetSources.atomicHabits("3rd Law · Ch 11-14", "PDF p. 112-150"),
                habitPrefill = HabitPrefill("lace up shoes and walk 2 minutes", "right after breakfast", "someone who always shows up", "Prime shoes by door", "👟")
            ),
            FourLawModule(
                id = "law_04",
                number = 4,
                title = "Make It Satisfying",
                stageName = "Stage 4 · Reward",
                inversionTitle = "Inversion: Make It Unsatisfying",
                corePrinciple = "What is immediately rewarded is repeated; what is immediately punished is avoided. Give long-term habits a crisp immediate win and pair bad habits with immediate social or tangible cost.",
                strategies = listOf(
                    LawStrategy("Immediate Reward Addition", "Close delayed-payoff habits with an instant small reward (checkmark, soothing scent, progress bar) that aligns with your goal.", "Ch 15, PDF p. 151-159"),
                    LawStrategy("Visual Habit Tracking", "Move a paper clip, mark an X, or tap your PebbleShift streak immediately after finishing.", "Ch 16, PDF p. 160-175"),
                    LawStrategy("Never Miss Twice", "Treat one miss as a blip and immediately return at the next opportunity so streaks recover fast.", "Ch 16, PDF p. 165-170"),
                    LawStrategy("Accountability & Habit Contracts", "Sign a specific habit promise with a trusted partner and clear stakes to make quitting immediately uncomfortable.", "Ch 17, PDF p. 176-183")
                ),
                buildGoodSteps = listOf(
                    "Identify habits whose benefits take months to appear (exercise, saving, deep study).",
                    "Attach an immediate, healthy celebration right after finishing—plus check off PebbleShift immediately.",
                    "Keep a 2-minute recovery floor ready so you Never Miss Twice.",
                    "Share a weekly goal or simple habit contract with a reliable accountability partner."
                ),
                breakBadSteps = listOf(
                    "Make giving in immediately costly—for example, sending $10 to a friend or doing an extra chore whenever you slip.",
                    "Put social eyes on the behavior through public or buddy check-ins.",
                    "Track streak avoidance visually so breaking discipline feels tangible right away."
                ),
                goodExample = "Trent Dyrsmid moving one paper clip from jar to jar after every sales call—turning hard effort into immediate visual satisfaction.",
                badExample = "Texting a friend a weekly habit contract: 'If I skip my workout twice this week, I buy dinner on Friday.'",
                commonMistakes = listOf(
                    "Tracking 12 habits at once until logging feels like a second job.",
                    "Rewarding good habits with treats that undo the habit's benefit.",
                    "Setting accountability stakes so mild that skipping feels painless."
                ),
                checklist = listOf(
                    "Good habit includes a clean immediate win or celebration",
                    "Visual progress tracker is easy and updated right after acting",
                    "I have a 2-minute 'Never Miss Twice' recovery plan",
                    "High-stakes habits have an accountability partner or contract",
                    "Bad habits carry a real immediate consequence",
                    "Progress feels rewarding day by day"
                ),
                bookCrossReferences = listOf(
                    LawCrossBookRow("Thinking, Fast & Slow", "Daniel Kahneman", "Design a satisfying Peak-End finish so your Remembering Self looks forward to tomorrow."),
                    LawCrossBookRow("The Compound Effect", "Darren Hardy", "Guard unbroken streaks until Big Mo delivers effortless rewards."),
                    LawCrossBookRow("Dare to Lead", "Brené Brown", "Ground accountability in BRAVING trust and honest vulnerability."),
                    LawCrossBookRow("Can't Hurt Me", "David Goggins", "Fill your Cookie Jar with earned wins to fuel tougher days."),
                    LawCrossBookRow("Grit", "Angela Duckworth", "Celebrate deliberate stretch milestones along your multi-year climb."),
                    LawCrossBookRow("Psychology of Money", "Morgan Housel", "Watch steady compound growth and safety buffers build peace of mind."),
                    LawCrossBookRow("Drive", "Daniel H. Pink", "Feel genuine intrinsic joy from visible mastery progress."),
                    LawCrossBookRow("Getting Things Done", "David Allen", "Close loops in a trusted Weekly Review for calm 'mind like water' relief."),
                    LawCrossBookRow("Ikigai", "García & Miralles", "Savor unhurried flow and shared joy inside your circle.")
                ),
                source = MindsetSources.atomicHabits("4th Law · Ch 15-17", "PDF p. 151-183"),
                habitPrefill = HabitPrefill("log and review my daily wins", "at 9:00 PM at my desk", "someone who honors streaks", "Immediate visual reward", "✅")
            )
        )
    }
}
