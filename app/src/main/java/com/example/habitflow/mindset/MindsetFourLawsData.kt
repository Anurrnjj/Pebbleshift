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
            buildGoodSummary = "Audit routines, set time & place, stack onto daily anchors, keep cues visible.",
            breakBadTitle = "Make It Invisible",
            breakBadSummary = "Reduce exposure and remove tempting triggers from sight."
        ),
        CheatSheetRow(
            lawNumber = "2nd Law (Craving)",
            buildGoodTitle = "Make It Attractive",
            buildGoodSummary = "Bundle with something fun, create an inviting setup, join supportive people, shift to 'get to'.",
            breakBadTitle = "Make It Unattractive",
            breakBadSummary = "Reframe mindset by highlighting the immediate downsides of giving in."
        ),
        CheatSheetRow(
            lawNumber = "3rd Law (Response)",
            buildGoodTitle = "Make It Easy",
            buildGoodSummary = "Cut extra steps, prep your space ahead, shrink to 2 minutes, nail key turning points.",
            breakBadTitle = "Make It Difficult",
            breakBadSummary = "Add extra steps in the way and use upfront locks against temptation."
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
                    LawStrategy("Habits Scorecard", "Write down your day in order and tag each habit + (helpful), - (unhelpful), or = (neutral). Naming habits aloud—like rail workers calling out safety checks—pulls them off autopilot.", "Ch 4"),
                    LawStrategy("Implementation Intention", "Write 'I will [BEHAVIOR] at [TIME] in [LOCATION]' so a clear moment and spot trigger action automatically. In one exercise study, 91% of planners worked out vs. 35–38% without a plan.", "Ch 5"),
                    LawStrategy("Habit Stacking", "Chain onto an existing routine: 'After [CURRENT HABIT], I will [NEW HABIT].' Build seamless morning or evening flows.", "Ch 5"),
                    LawStrategy("Environment Design", "Place visual cues right in your line of sight and keep one physical space dedicated to one purpose.", "Ch 6"),
                    LawStrategy("Make It Invisible (Inversion)", "Self-control works best short term—remove distractions from view instead of testing willpower all day.", "Ch 7")
                ),
                buildGoodSteps = listOf(
                    "List your current routine and tag each action + (helpful), - (unhelpful), or = (neutral) to spot hidden triggers.",
                    "Write your Implementation Intention: 'I will read 1 page at 9:30 PM in my bed.'",
                    "Link it with a Habit Stack: 'After I brush my teeth at night, I will open my book on my pillow.'",
                    "Design your space: keep the book visibly on your pillow and charge your phone outside the bedroom.",
                    "Test for 7 days and adjust where you place the cue until starting takes almost no thought."
                ),
                breakBadSteps = listOf(
                    "Identify the exact cues sparking the bad habit (time of day, walking into the kitchen, stress, or your phone on the couch).",
                    "Make cues invisible: don't buy trigger snacks, move leftovers high out of sight, and log out of distracting apps.",
                    "Swap contexts or create a clear closing cue (like brushing your teeth right after dinner to signal the kitchen is closed)."
                ),
                goodExample = "Keeping a guitar on a stand in the center of your living room—instead of zipped inside a closet—leads you to pick it up and practice far more often.",
                badExample = "To watch less late-night TV, store the remote in a drawer, log out of streaming, and place a book on the coffee table.",
                commonMistakes = listOf(
                    "Leaving time and location vague ('sometime tomorrow').",
                    "Mismatching frequencies—like stacking a weekly habit onto a daily anchor or vice versa.",
                    "Relying on memory instead of visual environment triggers.",
                    "Keeping bad cues sitting on your desk while trying to 'be strong'."
                ),
                checklist = listOf(
                    "I can spot my cue instantly without thinking",
                    "I wrote a specific Implementation Intention (Time + Place)",
                    "I defined an 'After [Current], I will [New]' Habit Stack",
                    "My environment puts good cues in plain sight and hides bad ones",
                    "My spaces respect One Space, One Purpose",
                    "I completed a Habits Scorecard (+ / - / =)"
                ),
                bookCrossReferences = listOf(
                    LawCrossBookRow("The Power of Habit", "Charles Duhigg", "Diagnose the cue (time, place, mood, people, preceding action) and anchor one core keystone habit."),
                    LawCrossBookRow("Getting Things Done", "David Allen", "Capture every unfinished task into an external inbox so nothing hides silently in your head."),
                    LawCrossBookRow("Deep Work", "Cal Newport", "Set clear ritual boundaries: where you focus, how long, and strict distraction bans."),
                    LawCrossBookRow("The 7 Habits of Highly Effective People", "Stephen R. Covey", "Begin with the end in mind—a written mission makes daily priorities unmistakable."),
                    LawCrossBookRow("Mindset", "Carol Dweck", "Catch fixed-mindset trigger thoughts the moment challenge appears."),
                    LawCrossBookRow("Essentialism", "Greg McKeown", "Separate the vital few visibly from trivial noise."),
                    LawCrossBookRow("Can't Hurt Me", "David Goggins", "Use blunt, honest mirror check-ins so the truth stays unmistakably visible."),
                    LawCrossBookRow("The War of Art", "Steven Pressfield", "Recognize procrastination urges immediately as signals of meaningful work."),
                    LawCrossBookRow("The Four Agreements", "Don Miguel Ruiz", "Notice automatic mental chatter and everyday speech habits clearly.")
                ),
                source = MindsetSources.atomicHabits("1st Law · Ch 4–7"),
                habitPrefill = HabitPrefill("read 1 page", "after brushing my teeth at 9:30 PM by my bed", "a daily reader", "Book placed on pillow", "📖")
            ),
            FourLawModule(
                id = "law_02",
                number = 2,
                title = "Make It Attractive",
                stageName = "Stage 2 · Craving",
                inversionTitle = "Inversion: Make It Unattractive",
                corePrinciple = "Craving is the engine behind every habit—dopamine spikes while you look forward to a reward, not only when you get it. The more inviting a habit feels, the stronger the pull to start.",
                strategies = listOf(
                    LawStrategy("Temptation Bundling", "Pair a habit you NEED with an activity you WANT: 'Only enjoy [WANT] while doing [NEED].'", "Ch 8"),
                    LawStrategy("Create an Inviting Setup", "Just as junk food and social feeds use exaggerated hooks to grab attention, make your good habit's setup look and feel genuinely appealing before you begin.", "Ch 8"),
                    LawStrategy("Supportive Tribe", "Join groups where your desired habit is normal—we naturally imitate people who are close to us, the majority around us, and those we admire.", "Ch 9"),
                    LawStrategy("Mindset Reframing", "Rewrite 'I have to' burdens into 'I get to' opportunities by linking cues to benefits you genuinely value.", "Ch 10"),
                    LawStrategy("Make It Unattractive (Inversion)", "Spot the underlying craving behind a bad habit and vividly spotlight the true downsides of giving in.", "Ch 10")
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
                    "Spend more time in environments and groups where the bad habit feels out of place and healthy choices are normal."
                ),
                goodExample = "Save your favorite show exclusively for when you pedal on a stationary bike or stretch after work.",
                badExample = "Check your monthly savings progress right before opening a shopping app so impulsive late-night buying loses its appeal.",
                commonMistakes = listOf(
                    "Enjoying the bundled 'want' even when skipping the needed habit.",
                    "Trying to out-willpower a social circle that treats unhealthy routines as normal.",
                    "Focusing purely on aesthetic upgrades while leaving friction high."
                ),
                checklist = listOf(
                    "I paired a specific enjoyable treat exclusively with a habit I need to do",
                    "My habit ritual looks and feels inviting to begin",
                    "I'm connected to a peer or group supporting this habit",
                    "I reframed 'I have to' into 'I get to' benefits",
                    "Unwanted habits have their true costs clearly in mind",
                    "I feel genuine anticipation before starting"
                ),
                bookCrossReferences = listOf(
                    LawCrossBookRow("Drive", "Daniel H. Pink", "Harness intrinsic Autonomy, Mastery, and Purpose instead of hollow external bribes."),
                    LawCrossBookRow("Ikigai", "Héctor García & Francesc Miralles", "Connect routines to joy, personal craft, and a lifelong circle of close friends."),
                    LawCrossBookRow("The Subtle Art of Not Giving a F*ck", "Mark Manson", "Choose a worthy struggle whose daily work reflects your real values."),
                    LawCrossBookRow("Grit", "Angela Duckworth", "Cultivate genuine personal interest and meaningful purpose."),
                    LawCrossBookRow("Mindset", "Carol Dweck", "Praise growth, curiosity, and smart strategies to make effort rewarding."),
                    LawCrossBookRow("Man's Search for Meaning", "Viktor Frankl", "Anchor endurance in deep personal meaning—knowing 'why' transforms 'how'."),
                    LawCrossBookRow("Thinking, Fast and Slow", "Daniel Kahneman", "Frame habits using loss aversion and vivid, memorable endings."),
                    LawCrossBookRow("Dare to Lead", "Brené Brown", "Bring authentic courage and connection into shared accountability."),
                    LawCrossBookRow("The Alchemist", "Paulo Coelho", "Commit to a deeply meaningful personal calling so energy follows action.")
                ),
                source = MindsetSources.atomicHabits("2nd Law · Ch 8–10"),
                habitPrefill = HabitPrefill("walk while listening to favorite podcast", "at 5:30 PM around the block", "someone who enjoys movement", "Temptation bundle", "🎧")
            ),
            FourLawModule(
                id = "law_03",
                number = 3,
                title = "Make It Easy",
                stageName = "Stage 3 · Response",
                inversionTitle = "Inversion: Make It Difficult",
                corePrinciple = "We naturally default to the easiest option. Make starting so simple—with few steps and a 2-minute opening move—that showing up becomes effortless before you worry about scaling up.",
                strategies = listOf(
                    LawStrategy("Reps Over Planning", "Choose real repetitions over endless planning; doing a habit frequently makes it automatic far faster than chasing perfection.", "Ch 11"),
                    LawStrategy("Reduce Friction", "Trim setup down to 3 steps or fewer by prepping gear and resetting your space the night before.", "Ch 12"),
                    LawStrategy("Two-Minute Gateway Rule", "Shrink any starting habit to under 2 minutes ('read 1 page', 'lace running shoes') so starting feels effortless.", "Ch 13"),
                    LawStrategy("Design Decisive Moments", "Script fork-in-the-road choices (right after work, right after dinner) so good routines cascade naturally.", "Ch 13"),
                    LawStrategy("Commitment Devices (Inversion)", "Lock out future distractions with one-time upfront moves like app blockers, auto-transfers, or smaller plates.", "Ch 14")
                ),
                buildGoodSteps = listOf(
                    "Shrink the starting bar to a genuine 2-minute version you can do even when tired.",
                    "Count setup steps and remove at least two tonight (lay out clothes, fill water, leave notes open).",
                    "Focus on daily show-up reps for 2 weeks before increasing time or difficulty.",
                    "Set up one upfront helper—like an automatic reminder, packed gym bag, or blocked distractions—so tomorrow's right choice takes far less willpower."
                ),
                breakBadSteps = listOf(
                    "Count the steps to your unwanted habit and intentionally push it 5 or more steps away.",
                    "Put your phone charger outside the bedroom, switch your screen to grayscale, or unplug the TV after use.",
                    "Install an app blocker or set up an automatic time limit so giving in on impulse takes real effort."
                ),
                goodExample = "Laying workout clothes and shoes out before sleep lets morning exercise start with one easy step—lacing up and stepping out.",
                badExample = "To break the habit of going out and putting off his novel 'The Hunchback of Notre-Dame', author Victor Hugo had his assistant lock away all his clothes except a large shawl so staying at his desk was the only practical choice.",
                commonMistakes = listOf(
                    "Starting with an exhausting 60-minute daily plan that collapses on busy days.",
                    "Mistaking planning and buying gear ('motion') for actual habit reps ('action').",
                    "Never scaling up gently once the 2-minute gateway becomes effortless.",
                    "Using weak locks that can be dismissed in one second."
                ),
                checklist = listOf(
                    "My habit has a crystal-clear 2-minute starter version",
                    "Starting takes 3 steps or fewer",
                    "Bad habits require 5 or more friction steps",
                    "My environment is primed the night before",
                    "One-time commitment devices lock out key temptations",
                    "Daily decisive moments have pre-set defaults"
                ),
                bookCrossReferences = listOf(
                    LawCrossBookRow("Getting Things Done", "David Allen", "Define the literal next physical action and finish under-2-minute tasks immediately."),
                    LawCrossBookRow("Make Your Bed", "William H. McRaven", "Win the first 2-minute task of the day to kick off a clean domino chain."),
                    LawCrossBookRow("Essentialism", "Greg McKeown", "Subtract bottlenecks and build simple buffers around top priorities."),
                    LawCrossBookRow("Deep Work", "Cal Newport", "Eliminate shallow drains and start deep blocks with a tight checklist."),
                    LawCrossBookRow("The Psychology of Money", "Morgan Housel", "Automate reasonable habits that survive real-world stress."),
                    LawCrossBookRow("The War of Art", "Steven Pressfield", "Show up on a fixed pro schedule regardless of daily mood."),
                    LawCrossBookRow("The Compound Effect", "Darren Hardy", "Keep daily steps simple and consistent until momentum takes over."),
                    LawCrossBookRow("The Power of Habit", "Charles Duhigg", "Substitute an easier, healthier routine between the old cue and reward."),
                    LawCrossBookRow("The Four Agreements", "Don Miguel Ruiz", "Honor today's energy with your honest best rather than rigid perfection.")
                ),
                source = MindsetSources.atomicHabits("3rd Law · Ch 11–14"),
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
                    LawStrategy("Add an Immediate Reward", "Close delayed-payoff habits with an instant small reward (a checkmark, pleasant tea, or progress bar) that aligns with your goal.", "Ch 15"),
                    LawStrategy("Visual Habit Tracking", "Move a coin or paper clip between two jars, cross off a calendar box, or log your PebbleShift streak immediately after finishing.", "Ch 16"),
                    LawStrategy("Never Miss Twice", "Treat one miss as a blip and immediately return at the next opportunity so streaks recover fast.", "Ch 16"),
                    LawStrategy("Accountability & Habit Contracts", "Sign a specific habit promise with a trusted partner and clear stakes to make quitting immediately uncomfortable.", "Ch 17")
                ),
                buildGoodSteps = listOf(
                    "Identify habits whose benefits take months to appear (exercise, saving, deep study).",
                    "Attach an immediate, healthy celebration right after finishing—and check it off in PebbleShift right away.",
                    "Keep a tiny 2-minute backup version ready on hard days so you never miss twice.",
                    "Share a weekly goal or simple habit contract with a reliable accountability partner."
                ),
                breakBadSteps = listOf(
                    "Make giving in immediately costly—for example, owing a friend coffee or doing an extra chore whenever you slip.",
                    "Add social accountability through a buddy check-in or shared goal.",
                    "Visually track each day you resist the habit so breaking your clean streak feels tangible right away."
                ),
                goodExample = "Rookie stockbroker Trent Dyrsmid moved one paper clip from a full jar to an empty jar after every sales call—turning tedious effort into instant visual progress.",
                badExample = "Text a friend a simple habit contract: 'If I scroll social media in bed past 11 PM more than once this week, I'm buying you lunch on Friday.'",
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
                    LawCrossBookRow("Thinking, Fast and Slow", "Daniel Kahneman", "End every routine on a positive note—people judge experiences largely by their peak moment and ending."),
                    LawCrossBookRow("The Compound Effect", "Darren Hardy", "Guard unbroken streaks until momentum makes sticking with the habit far easier."),
                    LawCrossBookRow("Dare to Lead", "Brené Brown", "Ground accountability in trust, clear boundaries, and honest follow-through."),
                    LawCrossBookRow("Can't Hurt Me", "David Goggins", "Keep a mental list of past earned wins to draw confidence from on tougher days."),
                    LawCrossBookRow("Grit", "Angela Duckworth", "Celebrate deliberate stretch milestones along your multi-year climb."),
                    LawCrossBookRow("The Psychology of Money", "Morgan Housel", "Watch steady compound growth and safety buffers build peace of mind."),
                    LawCrossBookRow("Drive", "Daniel H. Pink", "Feel genuine intrinsic joy from visible mastery progress."),
                    LawCrossBookRow("Getting Things Done", "David Allen", "Clear unfinished tasks in a trusted Weekly Review for calm mental relief."),
                    LawCrossBookRow("Ikigai", "Héctor García & Francesc Miralles", "Savor unhurried focus and shared joy inside your circle of friends.")
                ),
                source = MindsetSources.atomicHabits("4th Law · Ch 15–17"),
                habitPrefill = HabitPrefill("log and review my daily wins", "at 9:00 PM at my desk", "someone who honors streaks", "Immediate visual reward", "✅")
            )
        )
    }
}
