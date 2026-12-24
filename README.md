# PebbleShift

**A free, 100% offline, open-source Android habit & to-do tracker inspired by *Atomic Habits* — zero paywalls, zero accounts, zero internet permission.**

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)](#installation)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](#tech-stack--structure)
[![Offline First](https://img.shields.io/badge/Network-100%25%20Offline-111827)](#privacy--offline-guarantee)
[![Build Android APK](https://github.com/Anurrnjj/Pebbleshift/actions/workflows/build-apk.yml/badge.svg)](https://github.com/Anurrnjj/Pebbleshift/actions/workflows/build-apk.yml)

---

## Installation

### Option 1: Download the APK (Easiest)
1. Open the [**Releases**](https://github.com/Anurrnjj/Pebbleshift/releases) page.
2. Download the latest `.apk` file on your Android phone (Android 8.0 / API 26 or newer).
3. Tap the downloaded file to install (allow installing from your browser or file manager if Android asks).

### Option 2: Build from Source
Requirements: **JDK 17** and the **Android SDK** (`compileSdk 35`).

```bash
git clone https://github.com/Anurrnjj/Pebbleshift.git
cd Pebbleshift

# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

The APK will be generated in `app/build/outputs/apk/debug/`.

---

## Why I Built PebbleShift

Hi, I'm **Anuranj**, a DevOps engineer.

After reading James Clear's ***Atomic Habits***, I went looking for a simple Android habit tracker to put those ideas into daily practice. Every app I installed had a catch:
- Essential features like unlimited habits, reminders, or analytics were locked behind a subscription.
- One missed day wiped a long streak straight back to `0`, making it feel pointless to keep going.
- Everyday real-life needs were missing — like taking medication 3 times a day for 14 days without cluttering a to-do list.
- Forced sign-ups, cloud sync lock-in, ads, or bloated screens.

So I decided to build the exact app I wanted to use every day — and open-source the entire thing under **GNU GPLv3** so anyone can use it for free, inspect the code, and make it better.

---

## Features

### 1. Habits — Build Who You Want to Become
Instead of checking off boring chores, each habit connects to **when** you'll do it, **where** you'll do it, and **who you're becoming** (e.g., *"I will read a book at 8:15 AM so I become a lifelong reader"*).
- **Easy check-ins:** Tap the circle or press-and-hold on any habit bar to finish it (with optional sound and gentle vibration).
- **Flexible days:** Pick daily or any custom weekdays.
- **2-minute start cue:** Save a tiny backup version for low-energy days.
- **Pause without losing data:** Archive habits anytime and restore them later.

### 2. To-Do List — Quick Tasks & Multi-Dose Schedules
Keep one-off tasks fast and clean, while also handling routines that run for a few days or weeks:
- **One-off tasks:** Add a task in seconds with an optional due date, reminder, swipe-to-delete (with Undo), and 1-tap reschedule (`Today`, `Tomorrow`, `+1 week`).
- **Multi-day & multiple-times-a-day tasks (like meds):** Flip on **Multi-day & daily times** to schedule things like *"Take meds 3× a day for 14 days"*.
  - Pick how many days (or an end date) and how many times per day (`1×`–`6×`).
  - Smart times are filled in automatically (and you can tap any time to change it).
  - Shows **one clean card per day** with tappable time buttons (`7 AM`, `2 PM`, `9:45 PM`) and a `2/3` progress ring — no cluttering your list with 3 separate cards.
  - Sends a reminder for each scheduled time, and lets you tap **Mark done**, **Snooze 15m**, or **Snooze 1h** right from the notification (with optional 10-minute auto-follow-ups if missed).

### 3. Progress — Honest Metrics Without Streak Guilt
Split cleanly into three views — **Habits**, **To-Do**, and **Badges** — so everything is easy to scan:
- **System Strength (0–100%):** Instead of resetting to zero after one missed day, your strength builds steadily as you show up and only dips slightly if you slip once.
- **Never Miss Twice alerts:** If you missed a habit yesterday, PebbleShift gently highlights it at the top today so one slip never turns into two.
- **Identity Votes:** Every completed habit counts as a vote for the person you're becoming — and the 14-day majority bar reminds you that winning >50% moves you forward.
- **12-Week Heatmap & Patterns:** See 3 months of consistency at a glance, spot which day of the week you usually dip on, and find your best time of day to stack new habits.
- **To-Do Insights:** Track your last 30 days of follow-through, weekly pace, how often you finish on time, multi-day course progress (e.g., `Take meds · Day 1/14 · 66%`), and your upcoming 7-day workload — with no fake "to-do streaks".
- **Badges & Milestones:** Earn repetition and streak badges per habit, plus shareable progress cards.

### 4. Mindset & Offline PDF Book Reader
- **Daily Mindset:** Curated *Atomic Habits* quotes, quick daily challenges (like *Scorecard Morning*), guided exercises (*Habit Stack*, *Implementation Intention*, *Identity Builder*), and principles you can turn into a habit or task in one tap.
- **Reading Room:** Import your own PDF books, highlight or underline text, bookmark pages, and track timed reading sessions right inside the app.

### 5. Widgets, Themes & Backups
- **3 Home-Screen Widgets:** Check off **Habits**, **To-Do** items (including multi-dose slots), or read your **Daily Mindset** quote straight from your home screen.
- **6 Liquid Glass Themes:** Choose from *Crimson, Ember, Sapphire, Emerald, Amethyst,* and *Titanium* in Dark, Light, or System mode — with a matching app icon that updates automatically.
- **Full JSON Backup & Restore:** Export everything (habits, history, tasks, multi-day logs, and settings) to a single local JSON file and restore it anytime on a new phone.

---

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/habits.jpg" width="220" alt="Habits screen" /><br /><b>Habits</b></td>
    <td align="center"><img src="docs/screenshots/todo_meds.jpg" width="220" alt="To-Do with multi-dose schedule" /><br /><b>To-Do &amp; Multi-Dose</b></td>
    <td align="center"><img src="docs/screenshots/progress_habits.jpg" width="220" alt="Habit progress and system strength" /><br /><b>Habit Progress</b></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/progress_todo.jpg" width="220" alt="To-Do progress and course adherence" /><br /><b>To-Do Analytics</b></td>
    <td align="center"><img src="docs/screenshots/mindset.jpg" width="220" alt="Mindset daily quotes and challenges" /><br /><b>Mindset &amp; Tools</b></td>
    <td align="center"><img src="docs/screenshots/themes.jpg" width="220" alt="Liquid glass themes and icons" /><br /><b>Themes &amp; Settings</b></td>
  </tr>
</table>

---

## Privacy & Offline Guarantee

PebbleShift has **zero network permissions** — `android.permission.INTERNET` is not even declared in `AndroidManifest.xml`.

The only permissions it asks for are:
- **Notifications (`POST_NOTIFICATIONS`)** — for your local habit and task reminders.
- **Exact Alarms (`SCHEDULE_EXACT_ALARM`)** — so reminders arrive on time.
- **Run at Startup (`RECEIVE_BOOT_COMPLETED`)** — so your reminders still fire after restarting your phone.
- **Brief Wake Lock (`WAKE_LOCK`)** — keeps the CPU awake for a moment while posting a due reminder on a locked screen.

No accounts. No servers. No analytics. No ads. Your data never leaves your device.

---

## Tech Stack & Structure

- **Language & UI:** Kotlin, Jetpack Compose (Material 3, custom Liquid Glass theme system)
- **Local Storage:** Room (SQLite, schema v8 with incremental migrations v1 → v8)
- **Architecture:** Coroutines, StateFlow, AndroidViewModel
- **System Integration:** AlarmManager, BroadcastReceivers, AppWidgetProvider (`RemoteViewsService`)

```text
app/src/main/java/com/example/habitflow/
├── HabitApp.kt                     # Room database setup & migrations (v1 -> v8)
├── MainActivity.kt                 # Entry point & widget deep links
├── data/
│   ├── Database.kt                 # Entities & DAOs (Habit, HabitEntry, Task, TaskOccurrenceLog, Reader)
│   ├── TaskSchedule.kt             # Multi-day & multi-dose recurrence rules & formatting
│   ├── Repository.kt               # Transactional IO & widget sync
│   └── BackupCodec.kt              # JSON backup validation & completion reconciliation
├── reminders/
│   └── Reminders.kt                # Exact alarms, Doze catch-up, notification actions & boot recovery
├── ui/
│   ├── Screens.kt                  # Habits, To-Do, and 3-lens Progress screens
│   ├── Creators.kt                 # Habit & Task/Course creation flows
│   ├── HabitViewModel.kt           # EMA strength, identity votes, streaks & To-Do analytics
│   ├── ProgressGraphs.kt           # Core charts & Atomic Habits visual components
│   ├── ProgressRevampComponents.kt # 12-week heatmap, Never Miss Twice & To-Do pulse cards
│   ├── HabitDetailSheet.kt         # Per-habit deep-dive insights
│   ├── TaskDetailSheet.kt          # Task & multi-dose course detail sheet
│   ├── Mindset*.kt                 # Mindset hub, exercises & detail sheets
│   ├── ReaderScreen.kt             # Offline PDF book reader & focus timer
│   └── Profile.kt                  # Profile, themes, icons, backups & About PebbleShift
├── mindset/                        # Offline Atomic Habits content catalog
├── reader/                         # Local PDF storage & reader logic
└── widget/                         # Habits, Tasks & Mindset home-screen widgets
```

---

## Contributing

Bug reports, ideas, and pull requests are always welcome!
1. Fork the repo and create a feature branch.
2. Make your changes and add/update unit tests under `app/src/test/`.
3. Run `./gradlew testDebugUnitTest assembleDebug` to verify everything passes.
4. Open a pull request explaining what you changed and why.

---

## About the Creator & License

- **Creator:** Built and maintained by **Anuranj** (DevOps Engineer) — [@Anurrnjj](https://github.com/Anurrnjj).
- **License:** Licensed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE). You are free to use, modify, and redistribute PebbleShift as long as derivative works stay open source under GPLv3.
- **Typography:** Uses *Plus Jakarta Sans* bundled locally for offline use under the SIL Open Font License ([licenses/PlusJakartaSans-OFL.txt](licenses/PlusJakartaSans-OFL.txt)).
- **Inspiration:** Built after reading *Atomic Habits* by James Clear. PebbleShift is an independent, unofficial open-source project and is not affiliated with James Clear.
