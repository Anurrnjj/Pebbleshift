# PebbleShift

Offline-first Android habit and task tracker. Completed tasks appear in an expanded, collapsible Completed section and can be unchecked. This revision has not been built or device-tested.

## Structure
- `data/Database.kt`: Room entities, DAOs and version 2 database. Version 1 to 2 migration preserves data and adds the archived flag.
- `data/Repository.kt`: IO data operations.
- `ui/HabitViewModel.kt`: StateFlow, statistics and schedule-aware streaks.
- `ui/Screens.kt`: dates, progress, habits, tasks and statistics.
- `ui/Profile.kt`: local profile/settings, achievements and JSON backup/restore.
- `reminders/Reminders.kt`: notifications, alarms and reboot rescheduling.

A habit has a weekday mask (Monday bit 0), optional reminder time and creation date. HabitEntry uses (habit ID, epoch day) as primary key: 1 is complete, 2 is legacy failed, absent is pending. Tasks are separate. Habit removal cascades to entries.

Streaks count consecutive **scheduled occurrences**, skipping non-scheduled days. A pending today does not break a streak until the day has passed. Each habit's best streak is calculated from its creation date; schedule changes are applied retroactively. The dashboard's best is the maximum individual best streak. Existing aggregate stats use all-scheduled-habits-completed days. Archived habits are excluded from aggregate daily scheduling; their history remains available for restoration.

The included Gradle 8.9 wrapper downloads Gradle on first use. Use JDK 17 and Android SDK 35. Run `./gradlew assembleDebug` or `gradlew.bat assembleDebug`. Building requires internet access; the app itself works offline.

## Limitations
Daily progress reminders and achievement notifications are not implemented. Account/cloud features are not included. Schedule edits apply retroactively. JSON restore replaces existing habit and task data.
