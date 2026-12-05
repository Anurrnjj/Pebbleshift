# PebbleShift

An offline-first Android habit tracker with separate one-off tasks. Opens on Habits and stores data locally in Room; there are no accounts, network calls, or analytics services.

## Schema and project structure

* `Habit`: id, name, emoji, cue/note, ISO weekday bitmask, nullable reminder minute-of-day, creation epoch day.
* `HabitEntry`: composite (habitId, epochDay) primary key, integer DONE/FAILED status; missing row means NONE. Foreign key cascades when a habit is deleted.
* `Task`: id, title, completion, optional due and reminder timestamps in epoch milliseconds.
* `HabitDao` and `TaskDao`: reactive list queries plus suspend CRUD. `Repository` serializes each status cycle in a Room transaction.

```
app/src/main/java/com/example/habitflow/
  HabitApp.kt                  Application, Room and services
  MainActivity.kt              Edge-to-edge Compose entry point
  data/Database.kt             Entities, DAOs and database
  data/Repository.kt           Transactional data operations
  ui/HabitViewModel.kt         StateFlow and background statistics
  ui/Screens.kt                Habits, date strip, sheets, tasks, charts
  reminders/Reminders.kt       AlarmManager, receiver, reboot recovery
app/src/main/AndroidManifest.xml
```

## Build

Open this directory in Android Studio with JDK 17 and Android SDK 35, allow Gradle sync, and run the `app` configuration on an API 26+ device. Or run `./gradlew assembleDebug` on macOS/Linux, or `gradlew.bat assembleDebug` on Windows. The included wrapper downloads Gradle 8.9 on first use. The build needs network access to download Android/Gradle dependencies; the app itself works offline. Android 13+ prompts for notification permission. Android 12+ uses exact alarms when permitted and falls back to inexact idle-capable alarms when not; the fallback may be delayed by the OS. Reminders are rebuilt after reboot and package replacement. If exact-alarm access is granted later, edit/save a reminder to reschedule it exactly.

## Behavior and metrics

* Tap a scheduled habit to cycle NONE → DONE → FAILED → NONE; edit via the pencil. The date strip spans one year either side of app launch. Habits show from their creation date on selected weekdays. Historical frequency changes apply retroactively; entries are retained when weekdays change.
* Completion rate is completed scheduled habit-days divided by all scheduled habit-days since each habit was created, including today. Completions are habit-days, not distinct calendar dates. Current/best streak counts consecutive scheduled calendar days where **all** scheduled habits were completed; unscheduled days are skipped and an incomplete today does not break the current streak until tomorrow. The never-miss-twice indicator flags any pair of consecutive missed scheduled days in history. Statistics exclude deleted habits, future dates and unscheduled entries.
* Chart shows last seven daily rates or six five-day rates over the last 30 days. Heatmap shows 30 calendar days. The colors distinguish completed, failed and no entry; off-schedule dates use the surface color.
* Swipe either way to delete tasks. Completed tasks can be expanded and unchecked. Reminder times must be in the future.
* System light/dark theme is followed automatically. Exact scheduling and notification delivery are subject to device OS power-management behavior. 90/120 Hz performance and alarm delivery cannot be guaranteed without profiling and testing on target devices. Lists have stable keys/content types, database writes use IO, and stats calculation uses Default; animated card colors currently recompose their card during animation.

## Validation

The source was prepared without an Android SDK or Gradle installation in the authoring environment, so a full Android build and device tests have not been run. Verify notification permissions, exact-alarm settings, reboot behavior, time-zone/DST changes, accessibility, and frame timing on real devices before release.
